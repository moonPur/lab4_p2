package ui;

import billing.Billing;
import exception.DataAccessException;
import exception.InvalidSubscriptionException;
import exception.SubscriptionNotFoundException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import model.CorporateSubscription;
import model.Option;
import model.Subscription;
import model.UserSubscription;

import java.util.List;
import java.util.stream.Collectors;

public class MainController {

    @FXML private TableView<Subscription> subscriptionsTable;
    @FXML private TableColumn<Subscription, String> emailCol;
    @FXML private TableColumn<Subscription, String> phoneCol;
    @FXML private TableColumn<Subscription, String> ownerCol;
    @FXML private TableColumn<Subscription, String> typeCol;
    @FXML private TableColumn<Subscription, String> planCol;
    @FXML private TableColumn<Subscription, Double> priceCol;
    @FXML private TableColumn<Subscription, String> optionsCol;
    @FXML private TableColumn<Subscription, Void> indexCol;   // -------------------------------------- new update ***
    @FXML private TableColumn<Subscription, String> statusCol;  // -------------------------------------- new update ***

    @FXML private TextField payEmailField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField ownerField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private ComboBox<String> planCombo;
    @FXML private TextField priceField;
    @FXML private TextField licensesField;

    @FXML private CheckBox cb4k;
    @FXML private CheckBox cbNoAds;
    @FXML private CheckBox cbCloud;

    @FXML private Label totalClientsLabel;
    @FXML private Label totalRevenueLabel;

    private Billing billing;
    private final ObservableList<Subscription> tableData = FXCollections.observableArrayList();

    public void setBilling(Billing billing) {
        this.billing = billing;
        refreshData();
    }

    @FXML
    public void initialize() {
        // 1. Настройка выпадающих списков
        typeCombo.setItems(FXCollections.observableArrayList("USER", "CORPORATE"));
        typeCombo.setValue("USER");
        planCombo.setItems(FXCollections.observableArrayList("BASIC", "STANDARD", "PREMIUM"));
        planCombo.setValue("STANDARD");

        // Активация поля лицензий только для CORPORATE
        typeCombo.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean isCorp = "CORPORATE".equals(newVal);
            licensesField.setDisable(!isCorp);
            if (!isCorp) licensesField.setText("1");
        });

        // При клике по строке таблицы подставляем Email в поле оплаты
        subscriptionsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            if (newSel != null && newSel.getEmail() != null) {
                payEmailField.setText(newSel.getEmail());
            }
        });

        // 2. Настройка колонок TableView
        emailCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        phoneCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        ownerCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOwnerName()));
        typeCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue() instanceof CorporateSubscription ? "Корпоративная" : "Личная"));
        planCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPlanName()));
        priceCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().calculateBillingPrice()));
        optionsCol.setCellValueFactory(c -> {
            List<Option> opts = c.getValue().getOptions();
            String text = (opts == null || opts.isEmpty())
                    ? "—"
                    : opts.stream().map(Option::getName).collect(Collectors.joining(", "));
            return new SimpleStringProperty(text);
        });

        subscriptionsTable.setItems(tableData);

        // ДОПОЛНЕНИЕ  Нумерация строк (1, 2, 3...)
        indexCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setText(null);
                } else {
                    setText(String.valueOf(getIndex() + 1));
                }
            }
        });

// ДОПОЛНЕНИЕ  Колонка статуса оплаты (с подсветкой цветом)
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().isPaid() ? "Оплачено" : "Не оплачено"
        ));
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(status);
                    if ("Оплачено".equals(status)) {
                        setStyle("-fx-text-fill: #2e7d32; -fx-font-weight: bold;"); // зелёный
                    } else {
                        setStyle("-fx-text-fill: #c62828;"); // красный
                    }
                }
            }
        });



    } // end initialize

    @FXML
    private void handleRegister() {
        try {
            String email = emailField.getText().trim();
            if (email.isEmpty()) {
                throw new InvalidSubscriptionException("Email клиента не может быть пустым!");
            }
            String phone = phoneField.getText().trim();
            String owner = ownerField.getText().trim();
            String type = typeCombo.getValue();
            String plan = planCombo.getValue();
            double basePrice = Double.parseDouble(priceField.getText().trim());

            Subscription sub;
            if ("CORPORATE".equals(type)) {
                int licenses = Integer.parseInt(licensesField.getText().trim());
                sub = new CorporateSubscription(owner, phone, basePrice, plan, licenses);
            } else {
                sub = new UserSubscription(owner, phone, basePrice, plan);
            }

            if (cb4k.isSelected()) sub.addOption(new Option("4K Ultra HD", 200.0));
            if (cbNoAds.isSelected()) sub.addOption(new Option("Без рекламы", 100.0));
            if (cbCloud.isSelected()) sub.addOption(new Option("Облачное хранилище", 150.0));

            billing.registerSubscription(email, sub);

            clearForm();
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Успех", "Подписка для " + email + " успешно зарегистрирована!");

        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Ошибка ввода", "Проверьте корректность чисел (цена и количество лицензий).");
        } catch (InvalidSubscriptionException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка регистрации", e.getMessage());
        }
    }

    @FXML
    private void handlePay() {
        try {
            String email = payEmailField.getText().trim();
            if (email.isEmpty()) {
                showAlert(Alert.AlertType.WARNING, "Внимание", "Выберите клиента в таблице или введите Email.");
                return;
            }
            billing.processPaymentByEmail(email);
            refreshData();
            showAlert(Alert.AlertType.INFORMATION, "Оплата проведена",
                    "Оплата для " + email + " успешно выполнена. Уведомление отправлено!");
        } catch (SubscriptionNotFoundException | DataAccessException e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка оплаты", e.getMessage());
        }
    }

    private void refreshData() {
        if (billing == null) return;
        tableData.setAll(billing.getAllSubscriptions());
        totalClientsLabel.setText("Активных клиентов: " + billing.getTotalSubscriptionsCount());
        totalRevenueLabel.setText(String.format("Прогнозируемая выручка: %.2f руб.", billing.calculateTotalRevenue()));
    }

    private void clearForm() {
        emailField.clear();
        phoneField.clear();
        ownerField.clear();
        priceField.clear();
        licensesField.setText("1");
        cb4k.setSelected(false);
        cbNoAds.setSelected(false);
        cbCloud.setSelected(false);
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
