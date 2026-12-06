package dev.kormova.ai;

import dev.kormova.config.AppProperties;
import dev.kormova.job.Job;
import dev.kormova.job.JobChangedEvent;
import dev.kormova.job.JobRepository;
import dev.kormova.job.JobStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Semantic layer over published jobs using Spring AI's {@link PgVectorStore}. Provides hybrid search hits and
 * profile-to-job cosine similarity for matching. Everything returns empty results when no embedding model is available.
 */
@Service
public class JobIndexService {
    private static final Logger log = LoggerFactory.getLogger(JobIndexService.class);

    private final AiGateway ai;
    private final JdbcTemplate jdbc;
    private final JobRepository jobs;
    private final int dimensions;
    private final TransactionTemplate readTx;
    private final Map<String, float[]> profileEmbeddings = new ConcurrentHashMap<>();
    private volatile PgVectorStore store;
    private volatile boolean indexing;

    public JobIndexService(AiGateway ai, JdbcTemplate jdbc, JobRepository jobs, AppProperties props, PlatformTransactionManager tx) {
        this.ai = ai;
        this.jdbc = jdbc;
        this.jobs = jobs;
        this.dimensions = props.ai().embeddingDimensions();
        this.readTx = new TransactionTemplate(tx);
        this.readTx.setReadOnly(true);
    }

    private Optional<PgVectorStore> store() {
        if (ai.embedding().isEmpty()) return Optional.empty();
        if (store == null) {
            synchronized (this) {
                if (store == null) {
                    store = PgVectorStore.builder(jdbc, ai.embeddingModelBean())
                            .dimensions(dimensions)
                            .distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
                            .indexType(PgVectorStore.PgIndexType.HNSW)
                            .initializeSchema(false)
                            .vectorTableName("vector_store")
                            .build();
                }
            }
        }
        return Optional.of(store);
    }

    public boolean available() {
        return store().isPresent();
    }

    public long indexedCount() {
        try {
            return Optional.ofNullable(jdbc.queryForObject("select count(*) from vector_store", Long.class)).orElse(0L);
        } catch (Exception e) {
            return 0;
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    @Async
    public void indexOnStartup() {
        if (store().isEmpty()) {
            log.info("Embedding model not available: job search and matching use keyword/skill fallbacks");
            return;
        }
        if (indexedCount() >= jobs.countByStatus(JobStatus.PUBLISHED)) return;
        reindexAll();
    }

    public synchronized int reindexAll() {
        var vs = store().orElse(null);
        if (vs == null || indexing) return 0;
        indexing = true;
        try {
            jdbc.update("delete from vector_store");
            var docs = readTx.execute(s -> jobs.findByStatus(JobStatus.PUBLISHED).stream().map(JobIndexService::toDocument).toList());
            for (int i = 0; i < docs.size(); i += 16) vs.add(docs.subList(i, Math.min(i + 16, docs.size())));
            log.info("Indexed {} jobs for semantic search", docs.size());
            return docs.size();
        } catch (Exception e) {
            log.warn("Semantic indexing failed: {}", e.getMessage());
            return 0;
        } finally {
            indexing = false;
        }
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void onJobChanged(JobChangedEvent event) {
        var vs = store().orElse(null);
        if (vs == null) return;
        try {
            vs.delete(List.of(docId(event.jobId())));
            var doc = readTx.execute(s -> jobs.findById(event.jobId()).filter(Job::isOpen).map(JobIndexService::toDocument).orElse(null));
            if (doc != null) vs.add(List.of(doc));
        } catch (Exception e) {
            log.warn("Could not re-index job {}: {}", event.jobId(), e.getMessage());
        }
    }

    /** Job ids ordered by semantic similarity to the query. */
    public List<Long> search(String query, int topK) {
        var vs = store().orElse(null);
        if (vs == null || query == null || query.isBlank()) return List.of();
        try {
            var docs = vs.similaritySearch(SearchRequest.builder().query(query).topK(topK).similarityThreshold(0.5).build());
            var ids = new ArrayList<Long>();
            for (var d : docs) {
                var id = d.getMetadata().get("jobId");
                if (id != null) ids.add(Long.valueOf(id.toString()));
            }
            return ids;
        } catch (Exception e) {
            log.warn("Semantic search failed, using keyword search only: {}", e.getMessage());
            return List.of();
        }
    }

    /** Cosine similarity between a profile text and each indexed job; empty without embeddings. */
    public Map<Long, Double> similarity(String cacheKey, String profileText, Collection<Long> jobIds) {
        if (jobIds.isEmpty() || store().isEmpty() || profileText == null || profileText.isBlank()) return Map.of();
        var key = cacheKey + ":" + profileText.hashCode();
        var vector = profileEmbeddings.get(key);
        if (vector == null) {
            vector = ai.embed(profileText).orElse(null);
            if (vector == null) return Map.of();
            profileEmbeddings.keySet().removeIf(k -> k.startsWith(cacheKey + ":"));
            profileEmbeddings.put(key, vector);
        }
        try {
            var literal = toLiteral(vector);
            var ids = "{" + String.join(",", jobIds.stream().map(String::valueOf).toList()) + "}";
            var out = new HashMap<Long, Double>();
            jdbc.query("select (metadata->>'jobId')::bigint as job_id, 1 - (embedding <=> ?::vector) as sim from vector_store "
                            + "where (metadata->>'jobId')::bigint = any(?::bigint[])",
                    rs -> {
                        out.put(rs.getLong("job_id"), rs.getDouble("sim"));
                    },
                    literal, ids);
            return out;
        } catch (Exception e) {
            log.warn("Similarity lookup failed: {}", e.getMessage());
            return Map.of();
        }
    }

    static String toLiteral(float[] v) {
        var sb = new StringBuilder("[");
        for (int i = 0; i < v.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(v[i]);
        }
        return sb.append(']').toString();
    }

    static String docId(Long jobId) {
        return UUID.nameUUIDFromBytes(("kormova-job-" + jobId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    static Document toDocument(Job j) {
        var text = j.getTitle() + " at " + j.getCompany().getName() + ". " + j.getCategory().label() + ", "
                + j.getExperienceLevel().label() + ", " + j.getWorkMode().label() + ". Skills: " + j.getSkills() + ". "
                + Objects.toString(j.getSummary(), "") + " " + Objects.toString(j.getDescription(), "");
        var content = text.length() > 1800 ? text.substring(0, 1800) : text;
        return new Document(docId(j.getId()), content, Map.of("jobId", j.getId(), "slug", j.getSlug(), "category", j.getCategory().name()));
    }
}
