package ca.campusbank.atm.model;

import java.math.BigDecimal;

public class Account {
	private final int accountId;
	private final String accountNumber;
	private final String customerName;
	private final BigDecimal balance;

	public Account(int id, String number, String name, BigDecimal balance) {
		this.accountId = id;
		this.accountNumber = number;
		this.customerName = name;
		this.balance = balance;
	}

	public int getAccountId() {
		return accountId;
	}

	public String getAccountNumber() {
		return accountNumber;
	}

	public String getCustomerName() {
		return customerName;
	}

	public BigDecimal getBalance() {
		return balance;
	}
}
