package fr.example.economy.market;

public class MarketOffer {

    private final String countryName;
    private final String resource;
    private final long quantity;
    private final long price;

    public MarketOffer(
            String countryName,
            String resource,
            long quantity,
            long price
    ) {
        this.countryName = countryName;
        this.resource = resource;
        this.quantity = quantity;
        this.price = price;
    }

    public String getCountryName() {
        return countryName;
    }

    public String getResource() {
        return resource;
    }

    public long getQuantity() {
        return quantity;
    }

    public long getPrice() {
        return price;
    }
}
