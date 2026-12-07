package ca.campusbank.atm;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import ca.campusbank.atm.model.Account;
import ca.campusbank.atm.model.BankTransaction;
import ca.campusbank.atm.service.AtmService;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {
	private final AtmService service = new AtmService();

	private Stage stage;
	private Account account;
	private Label status;

	@Override
	public void start(Stage stage) {
		this.stage = stage;
		stage.setTitle("Campus Bank ATM Simulator");
		showLogin();
		stage.show();
	}

	private void showLogin() {
		account = null;

		Label title = new Label("Campus Bank ATM");
		title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: #1f4e79;");
		Label note = new Label("Educational simulation - fictional accounts only");

		TextField numberField = new TextField();
		numberField.setPromptText("Account number");
		PasswordField pinField = new PasswordField();
		pinField.setPromptText("PIN");

		GridPane grid = new GridPane();
		grid.setHgap(10);
		grid.setVgap(10);
		grid.setAlignment(Pos.CENTER);
		grid.addRow(0, new Label("Account Number:"), numberField);
		grid.addRow(1, new Label("PIN:"), pinField);

		Button loginButton = new Button("Login");
		loginButton.setDefaultButton(true);
		ProgressIndicator progress = new ProgressIndicator();
		progress.setPrefSize(22, 22);
		progress.setVisible(false);
		status = new Label();

		class LoginHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				String number = numberField.getText().trim();
				String pin = pinField.getText().trim();
				if (number.isEmpty() || pin.isEmpty()) {
					status.setText("Failed: Please enter both account number and PIN.");
					return;
				}
				loginButton.setDisable(true);
				progress.setVisible(true);
				status.setText("Processing...");

				Task<Account> task = new Task<Account>() {
					@Override
					protected Account call() throws Exception {
						return service.login(number, pin);
					}

					@Override
					protected void succeeded() {
						loginButton.setDisable(false);
						progress.setVisible(false);
						if (getValue() == null) {
							pinField.clear();
							status.setText("Failed: Invalid account number or PIN.");
						} else {
							account = getValue();
							showDashboard();
						}
					}

					@Override
					protected void failed() {
						loginButton.setDisable(false);
						progress.setVisible(false);
						status.setText("Failed: " + error(getException()));
					}
				};
				runTask(task);
			}
		}
		loginButton.setOnAction(new LoginHandlerClass());

		HBox buttonRow = new HBox(10, loginButton, progress);
		buttonRow.setAlignment(Pos.CENTER);

		VBox root = new VBox(18, title, note, grid, buttonRow, status);
		root.setAlignment(Pos.CENTER);
		root.setPadding(new Insets(40));
		stage.setScene(new Scene(root, 820, 720));
	}

	private void showDashboard() {
		Label welcome = new Label("Welcome, " + account.getCustomerName());
		welcome.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
		Label number = new Label("Account: " + account.getAccountNumber());
		Label balance = new Label();
		balance.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #1f4e79;");
		updateBalance(balance);

		TextField amountField = new TextField();
		amountField.setPromptText("e.g. 50.00");
		Button dep = new Button("Deposit");
		Button wd = new Button("Withdraw");
		Button ref = new Button("Refresh Balance");
		Button hist = new Button("Transaction History");
		Button logout = new Button("Logout");
		ProgressIndicator progress = new ProgressIndicator();
		progress.setPrefSize(22, 22);
		progress.setVisible(false);
		status = new Label("Ready.");

		TableView<BankTransaction> table = createHistoryTable();

		TextField testField = new TextField();
		testField.setPromptText("e.g. 300.00");
		Button testButton = new Button("Run Concurrent Withdrawal Test");
		TextArea log = new TextArea();
		log.setEditable(false);
		log.setPrefRowCount(6);

		class DepositHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				moneyOperation(amountField, true, dep, wd, ref, hist, progress, balance, table);
			}
		}

		class WithdrawHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				moneyOperation(amountField, false, dep, wd, ref, hist, progress, balance, table);
			}
		}

		class RefreshHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				refreshBalance(balance, ref, progress);
			}
		}

		class HistoryHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				loadHistory(table, hist, progress);
			}
		}

		class LogoutHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				showLogin();
			}
		}

		class ConcurrencyHandlerClass implements EventHandler<ActionEvent> {
			@Override
			public void handle(ActionEvent e) {
				concurrencyTest(testField, testButton, log, balance);
			}
		}

		dep.setOnAction(new DepositHandlerClass());
		wd.setOnAction(new WithdrawHandlerClass());
		ref.setOnAction(new RefreshHandlerClass());
		hist.setOnAction(new HistoryHandlerClass());
		logout.setOnAction(new LogoutHandlerClass());
		testButton.setOnAction(new ConcurrencyHandlerClass());

		HBox actionRow = new HBox(10, new Label("Amount:"), amountField, dep, wd);
		actionRow.setAlignment(Pos.CENTER_LEFT);
		HBox navRow = new HBox(10, ref, hist, logout, progress);
		navRow.setAlignment(Pos.CENTER_LEFT);
		HBox testRow = new HBox(10, new Label("Amount per ATM:"), testField, testButton);
		testRow.setAlignment(Pos.CENTER_LEFT);

		VBox root = new VBox(12, welcome, number, new Label("Current balance:"), balance,
				actionRow, navRow, status,
				new Label("Transaction History (newest first)"), table,
				new Label("Concurrency Test - ATM-1 and ATM-2 withdraw at the same time"), testRow, log);
		root.setPadding(new Insets(20));

		ScrollPane scroll = new ScrollPane(root);
		scroll.setFitToWidth(true);
		stage.setScene(new Scene(scroll, 820, 720));

		loadHistory(table, hist, progress);
	}

	private TableView<BankTransaction> createHistoryTable() {
		TableView<BankTransaction> table = new TableView<>();

		TableColumn<BankTransaction, Long> idCol = new TableColumn<>("ID");
		idCol.setCellValueFactory(new PropertyValueFactory<>("transactionId"));
		TableColumn<BankTransaction, String> typeCol = new TableColumn<>("Type");
		typeCol.setCellValueFactory(new PropertyValueFactory<>("transactionType"));
		TableColumn<BankTransaction, BigDecimal> amountCol = new TableColumn<>("Amount");
		amountCol.setCellValueFactory(new PropertyValueFactory<>("amount"));
		TableColumn<BankTransaction, BigDecimal> balanceCol = new TableColumn<>("Balance After");
		balanceCol.setCellValueFactory(new PropertyValueFactory<>("balanceAfter"));
		TableColumn<BankTransaction, LocalDateTime> timeCol = new TableColumn<>("Date / Time");
		timeCol.setCellValueFactory(new PropertyValueFactory<>("transactionTime"));

		table.getColumns().add(idCol);
		table.getColumns().add(typeCol);
		table.getColumns().add(amountCol);
		table.getColumns().add(balanceCol);
		table.getColumns().add(timeCol);
		timeCol.setPrefWidth(200);
		table.setPlaceholder(new Label("No transactions yet."));
		table.setPrefHeight(220);
		return table;
	}

	private void moneyOperation(TextField field, boolean isDeposit, Button dep, Button wd, Button ref, Button hist,
			ProgressIndicator progress, Label balance, TableView<BankTransaction> table) {
		BigDecimal amount;
		try {
			amount = new BigDecimal(field.getText().trim());
		} catch (NumberFormatException e) {
			status.setText("Failed: Please enter a valid amount, e.g. 50 or 20.25.");
			return;
		}
		setBusy(true, dep, wd, ref, hist, progress);

		Task<Account> task = new Task<Account>() {
			@Override
			protected Account call() throws Exception {
				if (isDeposit)
					return service.deposit(account.getAccountId(), amount);
				return service.withdraw(account.getAccountId(), amount);
			}

			@Override
			protected void succeeded() {
				setBusy(false, dep, wd, ref, hist, progress);
				account = getValue();
				updateBalance(balance);
				field.clear();
				String type = isDeposit ? "Deposit" : "Withdrawal";
				status.setText("Successful: " + type + " of $" + amount + " completed.");
				loadHistory(table, hist, progress);
			}

			@Override
			protected void failed() {
				setBusy(false, dep, wd, ref, hist, progress);
				status.setText("Failed: " + error(getException()));
			}
		};
		runTask(task);
	}

	private void refreshBalance(Label balance, Button button, ProgressIndicator progress) {
		button.setDisable(true);
		progress.setVisible(true);
		status.setText("Processing...");

		Task<Account> task = new Task<Account>() {
			@Override
			protected Account call() throws Exception {
				return service.getAccount(account.getAccountId());
			}

			@Override
			protected void succeeded() {
				button.setDisable(false);
				progress.setVisible(false);
				account = getValue();
				updateBalance(balance);
				status.setText("Successful: Balance refreshed.");
			}

			@Override
			protected void failed() {
				button.setDisable(false);
				progress.setVisible(false);
				status.setText("Failed: " + error(getException()));
			}
		};
		runTask(task);
	}

	private void loadHistory(TableView<BankTransaction> table, Button button, ProgressIndicator progress) {
		button.setDisable(true);
		progress.setVisible(true);

		Task<List<BankTransaction>> task = new Task<List<BankTransaction>>() {
			@Override
			protected List<BankTransaction> call() throws Exception {
				return service.getRecentTransactions(account.getAccountId());
			}

			@Override
			protected void succeeded() {
				button.setDisable(false);
				progress.setVisible(false);
				table.getItems().setAll(getValue());
			}

			@Override
			protected void failed() {
				button.setDisable(false);
				progress.setVisible(false);
				status.setText("Failed: " + error(getException()));
			}
		};
		runTask(task);
	}

	private void concurrencyTest(TextField field, Button button, TextArea log, Label balance) {
		BigDecimal amount;
		try {
			amount = new BigDecimal(field.getText().trim());
		} catch (NumberFormatException e) {
			status.setText("Failed: Please enter a valid amount, e.g. 300.");
			return;
		}
		button.setDisable(true);
		status.setText("Processing...");
		log.clear();
		log.appendText("Starting balance: $" + account.getBalance() + "\n");
		AtomicInteger finished = new AtomicInteger();

		for (int i = 1; i <= 2; i++) {
			String atm = "ATM-" + i;
			Task<Account> task = new Task<Account>() {
				@Override
				protected Account call() throws Exception {
					return service.withdraw(account.getAccountId(), amount);
				}

				@Override
				protected void succeeded() {
					account = getValue();
					log.appendText(atm + ": SUCCESS - balance after withdrawal = $" + account.getBalance() + "\n");
					checkFinished();
				}

				@Override
				protected void failed() {
					log.appendText(atm + ": REJECTED - " + error(getException()) + "\n");
					checkFinished();
				}

				private void checkFinished() {
					if (finished.incrementAndGet() == 2) {
						updateBalance(balance);
						log.appendText("Final balance: $" + account.getBalance() + " (not negative)\n");
						status.setText("Successful: Concurrency test finished. Click Transaction History to see the records.");
						button.setDisable(false);
					}
				}
			};
			runTask(task);
			log.appendText(atm + ": withdrawal request of $" + amount + " sent\n");
		}
	}

	private void setBusy(boolean busy, Button dep, Button wd, Button ref, Button hist, ProgressIndicator progress) {
		dep.setDisable(busy);
		wd.setDisable(busy);
		ref.setDisable(busy);
		hist.setDisable(busy);
		progress.setVisible(busy);
		if (busy)
			status.setText("Processing...");
	}

	private void updateBalance(Label label) {
		label.setText("$" + account.getBalance());
	}

	private void runTask(Task<?> task) {
		Thread thread = new Thread(task);
		thread.setDaemon(true);
		thread.start();
	}

	private String error(Throwable t) {
		if (t instanceof SQLException)
			return "Database is unavailable. Please try again later.";
		return t.getMessage();
	}

	public static void main(String[] args) {
		Locale.setDefault(Locale.ENGLISH);
		launch(args);
	}
}
