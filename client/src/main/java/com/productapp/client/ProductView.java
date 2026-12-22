package com.productapp.client;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.util.function.Function;

public class ProductView extends BorderPane {

    private final ApiClient api;
    private final Runnable onLogout;

    private final TableView<Product> table = new TableView<>();
    private final TextField searchName = field("Name");
    private final TextField minPrice = field("Min price");
    private final TextField maxPrice = field("Max price");
    private final TextField name = new TextField();
    private final TextArea description = new TextArea();
    private final TextField price = new TextField();
    private final Label pageLabel = new Label();
    private final Button previous = new Button("Previous");
    private final Button next = new Button("Next");
    private final Button save = new Button("Add product");
    private final Button delete = new Button("Delete");

    private int page;
    private Integer editingId;

    public ProductView(ApiClient api, Runnable onLogout) {
        this.api = api;
        this.onLogout = onLogout;
        setPadding(new Insets(12));
        setTop(searchBar());
        setCenter(productTable());
        setRight(form());
        setBottom(pager());
    }

    public void load() {
        Ui.await(api.search(searchName.getText(), minPrice.getText(), maxPrice.getText(), page), result -> {
            // deleting the last row of the last page leaves us past the end
            if (result.items().isEmpty() && page > 0) {
                page--;
                load();
                return;
            }
            table.getItems().setAll(result.items());
            pageLabel.setText("Page %d of %d, %d products".formatted(
                    page + 1, Math.max(result.totalPages(), 1), result.totalItems()));
            previous.setDisable(page == 0);
            next.setDisable(page + 1 >= result.totalPages());
        }, this::failed);
    }

    private HBox searchBar() {
        Button search = new Button("Search");
        search.setOnAction(e -> {
            page = 0;
            load();
        });
        Button reset = new Button("Reset");
        reset.setOnAction(e -> {
            searchName.clear();
            minPrice.clear();
            maxPrice.clear();
            page = 0;
            load();
        });
        Button logout = new Button("Log out");
        logout.setOnAction(e -> onLogout.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bar = new HBox(8, searchName, minPrice, maxPrice, search, reset, spacer, logout);
        bar.setPadding(new Insets(0, 0, 10, 0));
        return bar;
    }

    private TableView<Product> productTable() {
        table.getColumns().add(column("Name", 180, Product::name));
        table.getColumns().add(column("Price", 100, p -> p.price().toPlainString()));
        table.getColumns().add(column("Description", 260, p -> p.description() == null ? "" : p.description()));
        table.getColumns().add(column("Created", 100, p -> p.createdAt().substring(0, 10)));
        table.setPlaceholder(new Label("No products found. Add one with the form on the right."));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                edit(selected);
            }
        });
        return table;
    }

    private VBox form() {
        Button clear = new Button("New");
        clear.setOnAction(e -> clearForm());
        save.setOnAction(e -> save());
        delete.setOnAction(e -> delete());
        delete.setDisable(true);
        description.setPrefRowCount(5);
        description.setWrapText(true);

        VBox form = new VBox(6,
                new Label("Name"), name,
                new Label("Description"), description,
                new Label("Price"), price,
                new HBox(8, save, clear, delete));
        form.setPadding(new Insets(0, 0, 0, 12));
        form.setPrefWidth(280);
        return form;
    }

    private HBox pager() {
        previous.setOnAction(e -> {
            page--;
            load();
        });
        next.setOnAction(e -> {
            page++;
            load();
        });
        HBox pager = new HBox(10, previous, pageLabel, next);
        pager.setAlignment(Pos.CENTER_LEFT);
        pager.setPadding(new Insets(10, 0, 0, 0));
        return pager;
    }

    private void save() {
        BigDecimal value;
        try {
            value = new BigDecimal(price.getText().trim());
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.ERROR, "Price must be a number, for example 49.90").showAndWait();
            return;
        }
        save.setDisable(true);
        Ui.await(api.save(editingId, name.getText(), description.getText(), value), ok -> {
            save.setDisable(false);
            clearForm();
            load();
        }, this::failed);
    }

    private void delete() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + name.getText() + "?");
        if (confirm.showAndWait().filter(ButtonType.OK::equals).isEmpty()) {
            return;
        }
        Ui.await(api.delete(editingId), ok -> {
            clearForm();
            load();
        }, this::failed);
    }

    private void edit(Product product) {
        editingId = product.id();
        name.setText(product.name());
        description.setText(product.description() == null ? "" : product.description());
        price.setText(product.price().toPlainString());
        save.setText("Save changes");
        delete.setDisable(false);
    }

    private void clearForm() {
        editingId = null;
        table.getSelectionModel().clearSelection();
        name.clear();
        description.clear();
        price.clear();
        save.setText("Add product");
        delete.setDisable(true);
    }

    private void failed(Throwable error) {
        save.setDisable(false);
        Ui.showError(error);
        if (error instanceof ApiException api && api.status() == 401) {
            onLogout.run();
        }
    }

    private static TextField field(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setPrefColumnCount(10);
        return field;
    }

    private static TableColumn<Product, String> column(String title, double width, Function<Product, String> value) {
        TableColumn<Product, String> column = new TableColumn<>(title);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new SimpleStringProperty(value.apply(cell.getValue())));
        return column;
    }
}
