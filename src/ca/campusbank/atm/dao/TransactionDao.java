package ca.campusbank.atm.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ca.campusbank.atm.model.BankTransaction;

public class TransactionDao {
	public List<BankTransaction> findRecent(int accountId) throws SQLException {
		String sql = "SELECT transaction_id,transaction_type,amount,balance_after,transaction_time FROM transactions "
				+ "WHERE account_id=? ORDER BY transaction_time DESC, transaction_id DESC LIMIT 20";
		List<BankTransaction> list = new ArrayList<>();
		try (Connection c = DatabaseConnection.getConnection();
				PreparedStatement p = c.prepareStatement(sql))
		{
			p.setInt(1, accountId);
			try (ResultSet r = p.executeQuery()) {
				while (r.next())
					list.add(new BankTransaction(r.getLong("transaction_id"), r.getString("transaction_type"),
							r.getBigDecimal("amount"), r.getBigDecimal("balance_after"),
							r.getTimestamp("transaction_time").toLocalDateTime()));
			}
		}
		return list;
	}
}
