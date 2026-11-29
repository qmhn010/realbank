package com.dshbank.store;

import com.dshbank.model.Account;
import com.dshbank.model.Loan;
import com.dshbank.model.Tx;
import com.dshbank.util.TimeUtil;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * YAML 持久化：accounts.yml（账户+存款+流水）、loans.yml（贷款）。
 */
public class BankStore {

    private final JavaPlugin plugin;
    private final File accountsFile;
    private final File loansFile;

    private final Map<UUID, Account> accounts = new LinkedHashMap<UUID, Account>();
    private final List<Loan> loans = new ArrayList<Loan>();

    private volatile boolean dirty;

    public BankStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.accountsFile = new File(plugin.getDataFolder(), "accounts.yml");
        this.loansFile = new File(plugin.getDataFolder(), "loans.yml");
    }

    // ------------------------------------------------------------------ 读取

    public void load() {
        accounts.clear();
        loans.clear();

        if (accountsFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(accountsFile);
            ConfigurationSection root = yaml.getConfigurationSection("accounts");
            if (root != null) {
                for (String key : root.getKeys(false)) {
                    ConfigurationSection sec = root.getConfigurationSection(key);
                    if (sec == null) {
                        continue;
                    }
                    UUID uuid;
                    try {
                        uuid = UUID.fromString(key);
                    } catch (IllegalArgumentException e) {
                        plugin.getLogger().warning("[RealBank] accounts.yml \u5ffd\u7565\u65e0\u6548 UUID\uff1a" + key);
                        continue;
                    }
                    try {
                        Account account = loadAccount(uuid, sec);
                        accounts.put(uuid, account);
                    } catch (Throwable t) {
                        plugin.getLogger().warning("[RealBank] \u8bfb\u53d6\u8d26\u6237 " + key + " \u5931\u8d25\uff1a" + t);
                    }
                }
            }
        }

        if (loansFile.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(loansFile);
            List<Map<?, ?>> list = yaml.getMapList("loans");
            if (list != null) {
                for (Map<?, ?> map : list) {
                    try {
                        Loan loan = loadLoan(map);
                        if (loan != null) {
                            loans.add(loan);
                        }
                    } catch (Throwable t) {
                        plugin.getLogger().warning("[RealBank] \u8bfb\u53d6\u8d37\u6b3e\u5931\u8d25\uff1a" + t);
                    }
                }
            }
        }

        plugin.getLogger().info("[RealBank] \u5df2\u8bfb\u53d6 " + accounts.size() + " \u4e2a\u8d26\u6237\u3001" + loans.size() + " \u7b14\u8d37\u6b3e\u3002");
        clearDirty();
    }

    private Account loadAccount(UUID uuid, ConfigurationSection sec) {
        Account account = new Account(uuid, sec.getString("name", uuid.toString().substring(0, 8)));
        account.setDeposit(sec.getDouble("deposit", 0D));
        account.setLastSettleHour(sec.getLong("last-settle-hour", TimeUtil.hour()));
        account.setTotalDeposited(sec.getDouble("total-deposited", 0D));
        account.setTotalWithdrawn(sec.getDouble("total-withdrawn", 0D));
        account.setTotalBorrowed(sec.getDouble("total-borrowed", 0D));
        account.setTotalRepaid(sec.getDouble("total-repaid", 0D));
        List<String> txs = sec.getStringList("txs");
        if (txs != null) {
            // 文件里是「新 -> 旧」，倒序 addTx 后仍保持「新 -> 旧」
            for (int i = txs.size() - 1; i >= 0; i--) {
                Tx tx = parseTx(txs.get(i));
                if (tx != null) {
                    account.addTx(tx);
                }
            }
        }
        return account;
    }

    private Loan loadLoan(Map<?, ?> map) {
        String id = str(map.get("id"));
        String uuidRaw = str(map.get("uuid"));
        if (id == null || uuidRaw == null) {
            return null;
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(uuidRaw);
        } catch (IllegalArgumentException e) {
            return null;
        }
        double principal = dbl(map.get("principal"), 0D);
        double interest = dbl(map.get("interest"), 0D);
        int termHours = (int) dbl(map.get("term-hours"), 24D);
        long startHour = (long) dbl(map.get("start-hour"), TimeUtil.hour());
        Loan loan = new Loan(id, uuid, str(map.get("name")), principal, interest, termHours, startHour);
        loan.setRepaid(dbl(map.get("repaid"), 0D));
        loan.setClosed(bool(map.get("closed")));
        return loan;
    }

    // ------------------------------------------------------------------ 写入

    public void save() {
        YamlConfiguration accountsYaml = new YamlConfiguration();
        for (Account account : accounts.values()) {
            String base = "accounts." + account.getUuid();
            accountsYaml.set(base + ".name", account.getName());
            accountsYaml.set(base + ".deposit", account.getDeposit());
            accountsYaml.set(base + ".last-settle-hour", account.getLastSettleHour());
            accountsYaml.set(base + ".total-deposited", account.getTotalDeposited());
            accountsYaml.set(base + ".total-withdrawn", account.getTotalWithdrawn());
            accountsYaml.set(base + ".total-borrowed", account.getTotalBorrowed());
            accountsYaml.set(base + ".total-repaid", account.getTotalRepaid());
            List<String> txs = new ArrayList<String>();
            for (Tx tx : account.getTxs()) {
                txs.add(tx.getTime() + "|" + tx.getType() + "|" + tx.getAmount() + "|" + tx.getAfter() + "|" + tx.getNote());
            }
            accountsYaml.set(base + ".txs", txs);
        }
        saveQuietly(accountsYaml, accountsFile);

        YamlConfiguration loansYaml = new YamlConfiguration();
        List<Map<String, Object>> list = new ArrayList<Map<String, Object>>();
        for (Loan loan : loans) {
            Map<String, Object> map = new LinkedHashMap<String, Object>();
            map.put("id", loan.getId());
            map.put("uuid", loan.getUuid().toString());
            map.put("name", loan.getName());
            map.put("principal", loan.getPrincipal());
            map.put("interest", loan.getInterest());
            map.put("term-hours", loan.getTermHours());
            map.put("start-hour", loan.getStartHour());
            map.put("due-hour", loan.getDueHour());
            map.put("repaid", loan.getRepaid());
            map.put("closed", loan.isClosed());
            list.add(map);
        }
        loansYaml.set("loans", list);
        saveQuietly(loansYaml, loansFile);

        clearDirty();
    }

    private void saveQuietly(YamlConfiguration yaml, File file) {
        try {
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("[RealBank] \u4fdd\u5b58 " + file.getName() + " \u5931\u8d25\uff1a" + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ 访问

    public Account getOrCreate(UUID uuid, String name) {
        Account account = accounts.get(uuid);
        if (account == null) {
            account = new Account(uuid, name == null ? uuid.toString().substring(0, 8) : name);
            account.setLastSettleHour(TimeUtil.hour());
            accounts.put(uuid, account);
            dirty = true;
        } else if (name != null && !name.isEmpty() && !name.equals(account.getName())) {
            account.setName(name);
            dirty = true;
        }
        return account;
    }

    public Account get(UUID uuid) {
        return accounts.get(uuid);
    }

    public Collection<Account> accounts() {
        return accounts.values();
    }

    public List<Loan> loans() {
        return loans;
    }

    // ------------------------------------------------------------------ 脏标记

    public void markDirty() {
        this.dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void clearDirty() {
        this.dirty = false;
    }

    // ------------------------------------------------------------------ 解析工具

    private Tx parseTx(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }
        String[] p = line.split("\\|", 5);
        if (p.length < 5) {
            return null;
        }
        try {
            long time = Long.parseLong(p[0].trim());
            double amount = Double.parseDouble(p[2].trim());
            double after = Double.parseDouble(p[3].trim());
            return new Tx(time, p[1].trim(), amount, after, p[4]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String str(Object o) {
        return o == null ? null : String.valueOf(o);
    }

    private static double dbl(Object o, double def) {
        if (o instanceof Number) {
            return ((Number) o).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(o));
        } catch (Exception e) {
            return def;
        }
    }

    private static boolean bool(Object o) {
        if (o instanceof Boolean) {
            return (Boolean) o;
        }
        return o != null && Boolean.parseBoolean(String.valueOf(o));
    }
}
