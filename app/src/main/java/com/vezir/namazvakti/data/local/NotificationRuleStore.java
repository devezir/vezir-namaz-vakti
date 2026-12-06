package com.vezir.namazvakti.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import com.vezir.namazvakti.domain.model.NotificationRule;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Bildirim ve alarm kurallarini SharedPreferences + org.json ile saklar (sifir kutuphane).
 * Varsayilan olarak 0 kural (bos) baslar.
 */
public class NotificationRuleStore {

    private static final String PREF_NAME = "vezir_notification_rules";
    private static final String KEY_RULES_JSON = "rules_json";

    private final SharedPreferences prefs;

    public NotificationRuleStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public List<NotificationRule> getRules() {
        List<NotificationRule> list = new ArrayList<NotificationRule>();
        String raw = prefs.getString(KEY_RULES_JSON, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                NotificationRule.RuleTarget target = parseEnum(
                        NotificationRule.RuleTarget.class,
                        o.optString("target"),
                        NotificationRule.RuleTarget.IMSAK
                );
                NotificationRule.TimingDirection timing = parseEnum(
                        NotificationRule.TimingDirection.class,
                        o.optString("timing"),
                        NotificationRule.TimingDirection.EXACT
                );
                NotificationRule.AlertType alertType = parseEnum(
                        NotificationRule.AlertType.class,
                        o.optString("alertType"),
                        NotificationRule.AlertType.SOUND_NOTIFICATION
                );
                NotificationRule.DayFilter dayFilter = parseEnum(
                        NotificationRule.DayFilter.class,
                        o.optString("dayFilter"),
                        NotificationRule.DayFilter.EVERY_DAY
                );
                list.add(new NotificationRule(
                        o.optString("id", UUID.randomUUID().toString()),
                        target,
                        timing,
                        o.optInt("offsetMinutes", 0),
                        alertType,
                        dayFilter,
                        o.optBoolean("enabled", true)
                ));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public void saveRules(List<NotificationRule> rules) {
        JSONArray arr = new JSONArray();
        try {
            for (NotificationRule r : rules) {
                JSONObject o = new JSONObject();
                o.put("id", r.getId());
                o.put("target", r.getTarget().name());
                o.put("timing", r.getTiming().name());
                o.put("offsetMinutes", r.getOffsetMinutes());
                o.put("alertType", r.getAlertType().name());
                o.put("dayFilter", r.getDayFilter().name());
                o.put("enabled", r.isEnabled());
                arr.put(o);
            }
        } catch (Exception ignored) {
        }
        prefs.edit().putString(KEY_RULES_JSON, arr.toString()).commit();
    }

    public void addRule(NotificationRule rule) {
        List<NotificationRule> rules = getRules();
        rules.add(rule);
        saveRules(rules);
    }

    public void updateRule(NotificationRule updated) {
        List<NotificationRule> rules = getRules();
        for (int i = 0; i < rules.size(); i++) {
            if (rules.get(i).getId().equals(updated.getId())) {
                rules.set(i, updated);
                break;
            }
        }
        saveRules(rules);
    }

    public void deleteRule(String id) {
        List<NotificationRule> rules = getRules();
        for (int i = rules.size() - 1; i >= 0; i--) {
            if (rules.get(i).getId().equals(id)) {
                rules.remove(i);
            }
        }
        saveRules(rules);
    }

    public void setRuleEnabled(String id, boolean enabled) {
        List<NotificationRule> rules = getRules();
        for (NotificationRule r : rules) {
            if (r.getId().equals(id)) {
                r.setEnabled(enabled);
            }
        }
        saveRules(rules);
    }

    public void addQuickStartSixPrayers() {
        List<NotificationRule> rules = getRules();
        NotificationRule.RuleTarget[] mainTargets = {
                NotificationRule.RuleTarget.IMSAK,
                NotificationRule.RuleTarget.GUNES,
                NotificationRule.RuleTarget.OGLE,
                NotificationRule.RuleTarget.IKINDI,
                NotificationRule.RuleTarget.AKSAM,
                NotificationRule.RuleTarget.YATSI
        };
        for (NotificationRule.RuleTarget t : mainTargets) {
            rules.add(new NotificationRule(
                    UUID.randomUUID().toString(),
                    t,
                    NotificationRule.TimingDirection.EXACT,
                    0,
                    NotificationRule.AlertType.SOUND_NOTIFICATION,
                    NotificationRule.DayFilter.EVERY_DAY,
                    true
            ));
        }
        saveRules(rules);
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> cls, String raw, E fallback) {
        if (raw == null || raw.isEmpty()) {
            return fallback;
        }
        try {
            return Enum.valueOf(cls, raw);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
