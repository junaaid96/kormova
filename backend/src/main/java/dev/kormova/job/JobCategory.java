package dev.kormova.job;

public enum JobCategory {
    ENGINEERING("Engineering", "code"),
    DATA_AI("Data & AI", "brain"),
    DESIGN("Design", "palette"),
    PRODUCT("Product", "compass"),
    MARKETING("Marketing", "megaphone"),
    SALES("Sales", "handshake"),
    CUSTOMER_SUCCESS("Customer Success", "headset"),
    FINANCE("Finance", "wallet"),
    PEOPLE("People & HR", "users"),
    OPERATIONS("Operations", "settings");

    private final String label;
    private final String icon;

    JobCategory(String label, String icon) {
        this.label = label;
        this.icon = icon;
    }

    public String label() {
        return label;
    }

    public String icon() {
        return icon;
    }
}
