package ca.campusbank.atm.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import ca.campusbank.atm.dao.*;
import ca.campusbank.atm.model.*;

public class AtmService {
	private final AccountDao accounts = new AccountDao();

	private final TransactionDao transactions = new TransactionDao();

	public Account login(String number, String pin) throws SQLException {
		return accounts.findByCredentials(number, pin);
	}

	public Account getAccount(int id) throws SQLException {
		Account account = accounts.findById(id);
		if (account == null)
			throw new IllegalArgumentException("Account not found.");
		return account;
	}

	public List<BankTransaction> getRecentTransactions(int id) throws SQLException {
		return transactions.findRecent(id);
	}

	public Account deposit(int id, BigDecimal amount) throws SQLException {
		validate(amount);
		return process(id, amount, "DEPOSIT");
	}

	public Account withdraw(int id, BigDecimal amount) throws SQLException {
		validate(amount);
		return process(id, amount, "WITHDRAWAL");
	}

	private Account process(int id, BigDecimal amount, String type) throws SQLException {
		try (Connection c = DatabaseConnection.getConnection()) {
			c.setAutoCommit(false);
			try {
				BigDecimal balance;
				try (PreparedStatement p = c.prepareStatement(
						"SELECT balance FROM accounts WHERE account_id=? FOR UPDATE")) {
					p.setInt(1, id);
					try (ResultSet r = p.executeQuery()) {
						if (!r.next())
							throw new IllegalArgumentException("Account not found.");
						balance = r.getBigDecimal("balance");
					}
				}

				try {
					Thread.sleep(2000);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new IllegalStateException("Operation was interrupted.");
				}

				BigDecimal newBalance;
				if (type.equals("DEPOSIT")) {
					newBalance = balance.add(amount);
				} else {
					newBalance = balance.subtract(amount);
				}
				if (newBalance.signum() < 0)
					throw new IllegalArgumentException("Insufficient funds. Available balance: $" + balance);

				try (PreparedStatement p = c.prepareStatement(
						"UPDATE accounts SET balance=? WHERE account_id=?")) {
					p.setBigDecimal(1, newBalance);
					p.setInt(2, id);
					p.executeUpdate();
				}

				try (PreparedStatement p = c.prepareStatement(
						"INSERT INTO transactions (account_id,transaction_type,amount,balance_after) VALUES (?,?,?,?)")) {
					p.setInt(1, id);
					p.setString(2, type);
					p.setBigDecimal(3, amount);
					p.setBigDecimal(4, newBalance);
					p.executeUpdate();
				}

				c.commit();
			} catch (SQLException | RuntimeException e) {
				c.rollback();
				throw e;
			}
		}
		return getAccount(id);
	}

	private void validate(BigDecimal amount) {
		if (amount == null || amount.signum() <= 0)
			throw new IllegalArgumentException("Amount must be greater than zero.");
		if (amount.scale() > 2)
			throw new IllegalArgumentException("Amount can have at most two decimal places.");
		if (amount.compareTo(new BigDecimal("1000000")) > 0)
			throw new IllegalArgumentException("Amount cannot be more than $1,000,000.");
	}
}
