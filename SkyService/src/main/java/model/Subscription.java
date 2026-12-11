package model;

import exception.InvalidSubscriptionException;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;

@Getter
@ToString
@SuperBuilder
@EqualsAndHashCode
public abstract class Subscription {
    private final String ownerName;
    private final String phone; // <-- Новое поле для номера телефона
    private final double baseMonthlyPrice;
    private final String planName;

    @Builder.Default
    private final List<Option> options = new ArrayList<>();

    @Setter
    private PromoCode appliedPromo;

    @Setter
    private String email;

    @Setter
    private boolean paid = false;

    // Основной конструктор с телефоном
    protected Subscription(String ownerName, String phone, double baseMonthlyPrice, String planName) {
        if (baseMonthlyPrice <= 0 || ownerName == null || ownerName.isBlank()) {
            throw new InvalidSubscriptionException("Некорректные данные подписки");
        }
        this.ownerName = ownerName;
        this.phone = (phone != null && !phone.isBlank()) ? phone : "Не указан";
        this.baseMonthlyPrice = baseMonthlyPrice;
        this.planName = planName != null ? planName.toUpperCase() : "STANDARD";
        this.options = new ArrayList<>();
    }

    // Перегруженный конструктор без телефона (чтобы не сломался старый код и тесты)
    protected Subscription(String ownerName, double baseMonthlyPrice, String planName) {
        this(ownerName, "Не указан", baseMonthlyPrice, planName);
    }

    public void addOption(Option option) {
        if (option == null) {
            throw new IllegalArgumentException("Опция не может быть null");
        }
        options.add(option);
    }

    protected double applyPromoDiscount(double price) {
        if (appliedPromo == null) {
            return price;
        }
        double safePercent = Math.max(0.0, Math.min(100.0, appliedPromo.getDiscountPercent()));
        return price * (1.0 - safePercent / 100.0);
    }

    protected double calculateOptionsTotal() {
        return options.stream()
                .mapToDouble(Option::getPrice)
                .sum();
    }

    public abstract double calculateBillingPrice();
}
