package com.masarifi.app.data.db

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.sql.Connection
import java.sql.DriverManager

/**
 * Runs the real MIGRATION_5_6 SQL against a v5-shaped SQLite database
 * (money columns REAL pounds) and checks the piasters that come out.
 */
class Migration5To6Test {

    private fun v5Database(): Connection {
        Class.forName("org.sqlite.JDBC")
        val db = DriverManager.getConnection("jdbc:sqlite::memory:")
        db.createStatement().use { st ->
            // v5 table shapes: exactly the columns/defaults Room had at version 5.
            st.execute(
                "CREATE TABLE accounts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                    "bankKey TEXT NOT NULL, type TEXT NOT NULL, balance REAL NOT NULL, creditLimit REAL NOT NULL, " +
                    "last4 TEXT NOT NULL, senderAliases TEXT NOT NULL, colorHex INTEGER NOT NULL, " +
                    "createdAt INTEGER NOT NULL, excludeFromTotal INTEGER NOT NULL DEFAULT 0, " +
                    "lastReportedBalance REAL, lastReportedAt INTEGER NOT NULL DEFAULT 0)"
            )
            st.execute(
                "CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, accountId INTEGER NOT NULL, " +
                    "toAccountId INTEGER, type TEXT NOT NULL, amount REAL NOT NULL, category TEXT NOT NULL, " +
                    "merchant TEXT NOT NULL, note TEXT NOT NULL, source TEXT NOT NULL, rawMessage TEXT NOT NULL, " +
                    "fingerprint TEXT NOT NULL, linkedTransferId INTEGER, timestamp INTEGER NOT NULL, " +
                    "photoUri TEXT NOT NULL DEFAULT '', tripTag TEXT NOT NULL DEFAULT '', reportedBalance REAL)"
            )
            st.execute(
                "CREATE TABLE commitments (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, kind TEXT NOT NULL, " +
                    "title TEXT NOT NULL, provider TEXT NOT NULL, amount REAL NOT NULL, dueDay INTEGER NOT NULL, " +
                    "totalMonths INTEGER NOT NULL, paidMonths INTEGER NOT NULL, startDateMillis INTEGER NOT NULL, " +
                    "gam3eyaTurn INTEGER NOT NULL, gam3eyaCollected INTEGER NOT NULL, interestRate REAL NOT NULL, " +
                    "payoutCycleMonths INTEGER NOT NULL, colorHex INTEGER NOT NULL, linkedAccountId INTEGER, " +
                    "billingCycle TEXT NOT NULL DEFAULT 'MONTHLY', whoAdds TEXT NOT NULL DEFAULT 'SMS', " +
                    "remindDaysBefore INTEGER NOT NULL DEFAULT 1, currency TEXT NOT NULL DEFAULT 'EGP', " +
                    "exchangeRate REAL NOT NULL DEFAULT 1.0, note TEXT NOT NULL DEFAULT '')"
            )
            st.execute(
                "CREATE TABLE category_budgets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "category TEXT NOT NULL, monthlyLimit REAL NOT NULL)"
            )
            st.execute(
                "CREATE TABLE debts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personName TEXT NOT NULL, " +
                    "amount REAL NOT NULL, isOwedToMe INTEGER NOT NULL, note TEXT NOT NULL, " +
                    "settled INTEGER NOT NULL, timestamp INTEGER NOT NULL)"
            )

            st.execute(
                "INSERT INTO accounts (id, name, bankKey, type, balance, creditLimit, last4, senderAliases, " +
                    "colorHex, createdAt, excludeFromTotal, lastReportedBalance, lastReportedAt) VALUES " +
                    "(11, 'CIB', 'cib', 'BANK', 1250.75, 5000.0, '4321', 'CIB', 123, 1700000000000, 0, 1300.25, 1700100000000)"
            )
            st.execute(
                "INSERT INTO accounts (id, name, bankKey, type, balance, creditLimit, last4, senderAliases, " +
                    "colorHex, createdAt, excludeFromTotal, lastReportedBalance, lastReportedAt) VALUES " +
                    "(12, 'Cash', 'cash', 'CASH', -99.995, 0.0, '', '', 456, 1700000100000, 1, NULL, 0)"
            )
            st.execute(
                "INSERT INTO transactions (id, accountId, toAccountId, type, amount, category, merchant, note, " +
                    "source, rawMessage, fingerprint, linkedTransferId, timestamp, photoUri, tripTag, reportedBalance) VALUES " +
                    "(21, 11, 12, 'TRANSFER', 500.5, 'Transfer', 'ATM', '', 'SMS', 'raw', 'fp', 22, 1700200000000, '', '', 750.25)"
            )
            st.execute(
                "INSERT INTO commitments (id, kind, title, provider, amount, dueDay, totalMonths, paidMonths, " +
                    "startDateMillis, gam3eyaTurn, gam3eyaCollected, interestRate, payoutCycleMonths, colorHex, " +
                    "linkedAccountId, billingCycle, whoAdds, remindDaysBefore, currency, exchangeRate, note) VALUES " +
                    "(31, 'SUBSCRIPTION', 'Netflix', 'Netflix', 9.99, 15, 0, 0, 1699000000000, 1, 0, 12.5, 1, 789, " +
                    "11, 'MONTHLY', 'SMS', 1, 'USD', 50.25, '')"
            )
            st.execute("INSERT INTO category_budgets (id, category, monthlyLimit) VALUES (71, 'Food', 4000.0)")
            st.execute(
                "INSERT INTO debts (id, personName, amount, isOwedToMe, note, settled, timestamp) VALUES " +
                    "(81, 'Ahmed', 750.005, 0, 'loan', 0, 1700300000000)"
            )
        }
        return db
    }

    private fun Connection.longOrNull(sql: String): Long? =
        createStatement().use { st ->
            st.executeQuery(sql).use { rs ->
                rs.next()
                val v = rs.getLong(1)
                if (rs.wasNull()) null else v
            }
        }

    private fun Connection.double(sql: String): Double =
        createStatement().use { st ->
            st.executeQuery(sql).use { rs -> rs.next(); rs.getDouble(1) }
        }

    private fun Connection.text(sql: String): String =
        createStatement().use { st ->
            st.executeQuery(sql).use { rs -> rs.next(); rs.getString(1) }
        }

    @Test
    fun migrationConvertsEveryMoneyColumnToPiasters() {
        val db = v5Database()
        db.createStatement().use { st ->
            MasarifiDatabase.MIGRATION_5_6_SQL.forEach { st.execute(it) }
        }

        // Accounts: balance, credit limit, reported balance; ids preserved.
        assertEquals(125075L, db.longOrNull("SELECT balance FROM accounts WHERE id = 11"))
        assertEquals(500000L, db.longOrNull("SELECT creditLimit FROM accounts WHERE id = 11"))
        assertEquals(130025L, db.longOrNull("SELECT lastReportedBalance FROM accounts WHERE id = 11"))
        // Negative balance rounds half away from zero; NULL reported stays NULL.
        assertEquals(-10000L, db.longOrNull("SELECT balance FROM accounts WHERE id = 12"))
        assertNull(db.longOrNull("SELECT lastReportedBalance FROM accounts WHERE id = 12"))

        // Transactions: amount and reported balance.
        assertEquals(50050L, db.longOrNull("SELECT amount FROM transactions WHERE id = 21"))
        assertEquals(75025L, db.longOrNull("SELECT reportedBalance FROM transactions WHERE id = 21"))
        assertEquals(22L, db.longOrNull("SELECT linkedTransferId FROM transactions WHERE id = 21"))

        // Commitments: amount becomes minor units of its own currency;
        // interest rate and FX rate are not money and stay REAL.
        assertEquals(999L, db.longOrNull("SELECT amount FROM commitments WHERE id = 31"))
        assertEquals(12.5, db.double("SELECT interestRate FROM commitments WHERE id = 31"), 0.0)
        assertEquals(50.25, db.double("SELECT exchangeRate FROM commitments WHERE id = 31"), 0.0)

        // Budgets and debts.
        assertEquals(400000L, db.longOrNull("SELECT monthlyLimit FROM category_budgets WHERE id = 71"))
        assertEquals(75001L, db.longOrNull("SELECT amount FROM debts WHERE id = 81"))

        // Declared types are INTEGER now, so Room's schema check passes.
        assertEquals("INTEGER", db.text("SELECT type FROM pragma_table_info('accounts') WHERE name = 'balance'"))
        assertEquals("INTEGER", db.text("SELECT type FROM pragma_table_info('transactions') WHERE name = 'amount'"))
        assertEquals("REAL", db.text("SELECT type FROM pragma_table_info('commitments') WHERE name = 'exchangeRate'"))

        // AUTOINCREMENT sequence survives the rebuild: next id continues past 12.
        db.createStatement().use { st ->
            st.execute(
                "INSERT INTO accounts (name, bankKey, type, balance, creditLimit, last4, senderAliases, " +
                    "colorHex, createdAt) VALUES ('New', 'cash', 'CASH', 0, 0, '', '', 1, 1700000200000)"
            )
        }
        assertEquals(13L, db.longOrNull("SELECT MAX(id) FROM accounts"))
        db.close()
    }
}
