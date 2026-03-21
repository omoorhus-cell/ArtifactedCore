package org.tekkabyte.artifactedCore.economy;

import org.tekkabyte.artifactedCore.data.DataService;
import org.tekkabyte.artifactedCore.data.PlayerState;

import java.util.UUID;

public final class EconomyService {
    private final DataService data;

    public EconomyService(DataService data) {
        this.data = data;
    }

    public long get(UUID uuid) {
        return data.get(uuid).balance;
    }

    public long getBalance(UUID uuid) {
        return get(uuid);
    }

    public String getFormattedBalance(UUID uuid) {
        return formatMoney(get(uuid));
    }

    public void set(UUID uuid, long amount) {
        data.get(uuid).balance = Math.max(0L, amount);
    }

    public void add(UUID uuid, long amount) {
        if (amount <= 0) return;
        PlayerState st = data.get(uuid);
        st.balance = Math.max(0L, st.balance + amount);
    }

    public boolean subtract(UUID uuid, long amount) {
        if (amount <= 0) return true;
        PlayerState st = data.get(uuid);
        if (st.balance < amount) return false;
        st.balance -= amount;
        return true;
    }

    public static String formatMoney(long amount) {
        long safe = Math.max(0L, amount);
        if (safe < 1000L) return String.valueOf(safe);

        String[] suffixes = {"K", "M", "B", "T", "Qa", "Qi", "Sx", "Sp", "Oc", "No", "Dc"};
        double value = safe;
        int suffixIndex = -1;

        while (value >= 1000.0 && suffixIndex + 1 < suffixes.length) {
            value /= 1000.0;
            suffixIndex++;
        }

        if (suffixIndex < 0) return String.valueOf(safe);
        String formatted = value >= 100.0
                ? String.format("%.0f", value)
                : (value >= 10.0 ? String.format("%.1f", value) : String.format("%.2f", value));



        if (formatted.contains(".")) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return formatted + suffixes[suffixIndex];
    }

    public String formatMoney(Number amount) {
        if (amount == null) return formatMoney(0L);
        return formatMoney(amount.longValue());
    }
}
