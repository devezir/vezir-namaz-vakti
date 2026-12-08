package com.vezir.namazvakti.ui.notifications;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.vezir.namazvakti.data.local.NotificationRuleStore;
import com.vezir.namazvakti.domain.model.NotificationRule;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.compat.BatteryCompat;
import com.vezir.namazvakti.platform.compat.NotificationCompat;
import com.vezir.namazvakti.platform.receiver.BootCompletedReceiver;
import com.vezir.namazvakti.ui.common.ThemeHelper;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;
import com.vezir.namazvakti.ui.health.HealthActivity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Kural tabanli Bildirim ve Alarm Merkezi.
 * Ekleme ve duzenleme ayni sayfa ici acilir (accordion) formu paylasir (pop-up yok).
 */
public class NotificationCenterActivity extends Activity {

    private NotificationRuleStore store;
    private LinearLayout healthWarnContainer;
    private LinearLayout addFormContainer;
    private LinearLayout listContainer;
    private Button quickStartBtn;
    private boolean addFormOpen = false;
    private String editingRuleId = null;

    private ScrollView scroll;
    private ThemeHelper.Palette palette;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        setTitle("Bildirim & Alarm Merkezi");
        store = new NotificationRuleStore(this);
        palette = ThemeHelper.getPalette(this);

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(palette.pageBg);
        UiInsetsHelper.applySystemBarInsets(scroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        healthWarnContainer = new LinearLayout(this);
        healthWarnContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(healthWarnContainer);

        Button addBtn = new Button(this);
        addBtn.setText("+ Yeni Bildirim / Alarm Kuralı Ekle");
        ThemeHelper.styleButton(addBtn, palette);
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addFormOpen = !addFormOpen;
                if (addFormOpen) {
                    editingRuleId = null;
                }
                renderAll();
            }
        });
        root.addView(addBtn);

        addFormContainer = new LinearLayout(this);
        addFormContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(addFormContainer);

        Button isfirarQuickBtn = new Button(this);
        isfirarQuickBtn.setText("+ İkindi Kerahat Öncesi Uyar (İsfirar − 15 dk)");
        ThemeHelper.styleButton(isfirarQuickBtn, palette);
        isfirarQuickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.addRule(new NotificationRule(
                        UUID.randomUUID().toString(),
                        NotificationRule.RuleTarget.ISFIRAR,
                        NotificationRule.TimingDirection.BEFORE,
                        15,
                        NotificationRule.AlertType.SOUND_NOTIFICATION,
                        NotificationRule.DayFilter.EVERY_DAY,
                        true
                ));
                BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                Toast.makeText(NotificationCenterActivity.this,
                        "İsfirar'dan 15 dk önce uyarı kuralı eklendi.", Toast.LENGTH_SHORT).show();
                renderAll();
            }
        });
        root.addView(isfirarQuickBtn);

        quickStartBtn = new Button(this);
        quickStartBtn.setText("Hızlı Başlangıç: 6 Vakit Tam Vaktinde Bildirim Ekle");
        ThemeHelper.styleButton(quickStartBtn, palette);
        quickStartBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.addQuickStartSixPrayers();
                BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                Toast.makeText(NotificationCenterActivity.this,
                        "6 vakit için standart bildirim kuralları eklendi.", Toast.LENGTH_SHORT).show();
                renderAll();
            }
        });
        root.addView(quickStartBtn);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setPadding(0, 20, 0, 0);
        root.addView(listContainer);

        scroll.addView(root);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAll();
    }

    private void renderAll() {
        renderHealthBanner();
        renderAddForm();
        renderRules();
    }

    private void renderHealthBanner() {
        healthWarnContainer.removeAllViews();
        List<String> issues = new ArrayList<String>();
        if (!NotificationCompat.areNotificationsAllowed(this)) {
            issues.add("Bildirim izni kapalı");
        }
        if (!AlarmCompat.canScheduleExactAlarms(this)) {
            issues.add("Tam zamanlı alarm izni kapalı");
        }
        if (!BatteryCompat.isIgnoringBatteryOptimizations(this)) {
            issues.add("Pil kısıtlaması aktif");
        }
        if (NotificationCompat.isDoNotDisturbActive(this)) {
            issues.add("Rahatsız Etme (DND) modu açık");
        }
        if (issues.isEmpty()) {
            healthWarnContainer.setVisibility(View.GONE);
            return;
        }
        healthWarnContainer.setVisibility(View.VISIBLE);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(palette.warnBg);
        card.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, 16);
        card.setLayoutParams(lp);

        StringBuilder sb = new StringBuilder("⚠ Bildirim/alarm sağlığı için dikkat:");
        for (String iss : issues) {
            sb.append("\n• ").append(iss);
        }
        TextView msg = new TextView(this);
        msg.setText(sb.toString());
        msg.setTextSize(13);
        msg.setTypeface(null, Typeface.BOLD);
        msg.setTextColor(palette.warnText);
        msg.setPadding(0, 0, 0, 12);
        card.addView(msg);

        Button goHealth = new Button(this);
        goHealth.setText("Uygulama Sağlığı'nı Aç");
        ThemeHelper.styleButton(goHealth, palette);
        goHealth.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(NotificationCenterActivity.this, HealthActivity.class));
            }
        });
        card.addView(goHealth);
        healthWarnContainer.addView(card);
    }

    private void renderAddForm() {
        addFormContainer.removeAllViews();
        if (!addFormOpen) {
            addFormContainer.setVisibility(View.GONE);
            return;
        }
        addFormContainer.setVisibility(View.VISIBLE);
        addFormContainer.addView(buildInlineRuleForm(null, new Runnable() {
            @Override
            public void run() {
                addFormOpen = false;
                renderAll();
            }
        }));
    }

    private void renderRules() {
        listContainer.removeAllViews();
        List<NotificationRule> rules = store.getRules();
        quickStartBtn.setVisibility(rules.isEmpty() ? View.VISIBLE : View.GONE);

        if (rules.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Henüz hiç bildirim veya alarm kuralı yok.\n"
                    + "Varsayılan olarak hiçbir bildirim gönderilmez. Yukarıdan kendi kurallarınızı ekleyebilirsiniz "
                    + "(örn. İmsak'tan 15 dk, 10 dk, 5 dk önce ayrı ayrı alarm).");
            empty.setTextSize(14);
            empty.setTextColor(palette.textSecondary);
            empty.setBackgroundColor(palette.cardBg);
            empty.setPadding(24, 24, 24, 24);
            listContainer.addView(empty);
            return;
        }

        for (final NotificationRule rule : rules) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(palette.cardBg);
            card.setPadding(24, 20, 24, 20);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMargins(0, 0, 0, 14);
            card.setLayoutParams(lp);

            TextView title = new TextView(this);
            title.setText(rule.formatSummary());
            title.setTextSize(15);
            title.setTypeface(null, Typeface.BOLD);
            title.setTextColor(rule.isEnabled() ? palette.textPrimary : palette.textSecondary);
            card.addView(title);

            TextView sub = new TextView(this);
            sub.setText("Günler: " + rule.getDayFilter().label);
            sub.setTextSize(13);
            sub.setTextColor(palette.textSecondary);
            sub.setPadding(0, 4, 0, 10);
            card.addView(sub);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);

            CheckBox activeCb = new CheckBox(this);
            activeCb.setText("Aktif");
            ThemeHelper.styleCheckBox(activeCb, palette);
            activeCb.setChecked(rule.isEnabled());
            activeCb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            activeCb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    store.setRuleEnabled(rule.getId(), isChecked);
                    BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                    renderRules();
                }
            });
            actions.addView(activeCb);

            final boolean isEditingThis = rule.getId().equals(editingRuleId);
            Button editBtn = new Button(this);
            editBtn.setText(isEditingThis ? "Kapat" : "Düzenle");
            ThemeHelper.styleButton(editBtn, palette);
            editBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (isEditingThis) {
                        editingRuleId = null;
                    } else {
                        editingRuleId = rule.getId();
                        addFormOpen = false;
                    }
                    renderAll();
                }
            });
            actions.addView(editBtn);

            Button delBtn = new Button(this);
            delBtn.setText("Sil");
            ThemeHelper.styleButton(delBtn, palette);
            delBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (rule.getId().equals(editingRuleId)) {
                        editingRuleId = null;
                    }
                    store.deleteRule(rule.getId());
                    BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                    renderAll();
                }
            });
            actions.addView(delBtn);

            card.addView(actions);

            if (isEditingThis) {
                card.addView(buildInlineRuleForm(rule, new Runnable() {
                    @Override
                    public void run() {
                        editingRuleId = null;
                        renderAll();
                    }
                }));
            }

            listContainer.addView(card);
        }
    }

    /**
     * Ekleme (existingRule == null) ve Duzenleme (existingRule != null) icin ortak sayfa ici form.
     */
    private View buildInlineRuleForm(final NotificationRule existingRule, final Runnable onCancel) {
        final boolean isEdit = (existingRule != null);

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setBackgroundColor(palette.cardAltBg);
        form.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams formLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        formLp.setMargins(0, 12, 0, 12);
        form.setLayoutParams(formLp);

        TextView header = new TextView(this);
        header.setText(isEdit ? "Kuralı Düzenle" : "Yeni Bildirim / Alarm Kuralı");
        header.setTextSize(15);
        header.setTypeface(null, Typeface.BOLD);
        header.setTextColor(palette.textAccent);
        header.setPadding(0, 0, 0, 8);
        form.addView(header);

        final NotificationRule.RuleTarget[] targets = NotificationRule.RuleTarget.values();
        String[] targetLabels = new String[targets.length];
        int targetSel = 0;
        for (int i = 0; i < targets.length; i++) {
            targetLabels[i] = targets[i].isExtra ? "· " + targets[i].label : targets[i].label;
            if (isEdit && targets[i] == existingRule.getTarget()) {
                targetSel = i;
            }
        }
        form.addView(makeLabel("Referans Vakit"));
        final Spinner targetSp = makeSpinner(targetLabels);
        targetSp.setSelection(targetSel);
        form.addView(targetSp);

        final NotificationRule.TimingDirection[] timings = NotificationRule.TimingDirection.values();
        String[] timingLabels = new String[timings.length];
        int timingSel = 0;
        for (int i = 0; i < timings.length; i++) {
            timingLabels[i] = timings[i].label;
            if (isEdit && timings[i] == existingRule.getTiming()) {
                timingSel = i;
            }
        }
        form.addView(makeLabel("Zamanlama"));
        final Spinner timingSp = makeSpinner(timingLabels);
        timingSp.setSelection(timingSel);
        form.addView(timingSp);

        final TextView offsetLabel = makeLabel("Dakika Farkı (1 – 180 dk)");
        form.addView(offsetLabel);
        final EditText offsetEdit = new EditText(this);
        offsetEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        offsetEdit.setTextColor(palette.textPrimary);
        offsetEdit.setText(isEdit && existingRule.getOffsetMinutes() > 0
                ? String.valueOf(existingRule.getOffsetMinutes())
                : "10");
        boolean showOffset = isEdit && existingRule.getTiming() != NotificationRule.TimingDirection.EXACT;
        offsetLabel.setVisibility(showOffset ? View.VISIBLE : View.GONE);
        offsetEdit.setVisibility(showOffset ? View.VISIBLE : View.GONE);
        form.addView(offsetEdit);

        timingSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int vis = (timings[position] != NotificationRule.TimingDirection.EXACT)
                        ? View.VISIBLE
                        : View.GONE;
                offsetLabel.setVisibility(vis);
                offsetEdit.setVisibility(vis);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        final NotificationRule.AlertType[] alerts = NotificationRule.AlertType.values();
        String[] alertLabels = new String[alerts.length];
        int alertSel = 1;
        for (int i = 0; i < alerts.length; i++) {
            alertLabels[i] = alerts[i].label;
            if (isEdit && alerts[i] == existingRule.getAlertType()) {
                alertSel = i;
            }
        }
        form.addView(makeLabel("Uyarı Türü"));
        final Spinner alertSp = makeSpinner(alertLabels);
        alertSp.setSelection(alertSel);
        form.addView(alertSp);

        final NotificationRule.DayFilter[] days = NotificationRule.DayFilter.values();
        String[] dayLabels = new String[days.length];
        int daySel = 0;
        for (int i = 0; i < days.length; i++) {
            dayLabels[i] = days[i].label;
            if (isEdit && days[i] == existingRule.getDayFilter()) {
                daySel = i;
            }
        }
        form.addView(makeLabel("Günler"));
        final Spinner daySp = makeSpinner(dayLabels);
        daySp.setSelection(daySel);
        form.addView(daySp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.setPadding(0, 16, 0, 0);

        Button cancelBtn = new Button(this);
        cancelBtn.setText("İptal");
        ThemeHelper.styleButton(cancelBtn, palette);
        cancelBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        cancelBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onCancel.run();
            }
        });
        btnRow.addView(cancelBtn);

        Button saveBtn = new Button(this);
        saveBtn.setText(isEdit ? "Güncelle" : "Ekle");
        ThemeHelper.styleButton(saveBtn, palette);
        saveBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NotificationRule.RuleTarget target = targets[targetSp.getSelectedItemPosition()];
                NotificationRule.TimingDirection timing = timings[timingSp.getSelectedItemPosition()];
                int offset = 0;
                if (timing != NotificationRule.TimingDirection.EXACT) {
                    try {
                        offset = Integer.parseInt(offsetEdit.getText().toString().trim());
                    } catch (Exception e) {
                        offset = 10;
                    }
                }
                NotificationRule.AlertType alert = alerts[alertSp.getSelectedItemPosition()];
                NotificationRule.DayFilter day = days[daySp.getSelectedItemPosition()];

                if (isEdit) {
                    store.updateRule(new NotificationRule(
                            existingRule.getId(),
                            target, timing, offset, alert, day, existingRule.isEnabled()
                    ));
                    editingRuleId = null;
                    Toast.makeText(NotificationCenterActivity.this, "Kural güncellendi.", Toast.LENGTH_SHORT).show();
                } else {
                    store.addRule(new NotificationRule(
                            UUID.randomUUID().toString(),
                            target, timing, offset, alert, day, true
                    ));
                    addFormOpen = false;
                    Toast.makeText(NotificationCenterActivity.this, "Kural eklendi.", Toast.LENGTH_SHORT).show();
                }
                BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                renderAll();
            }
        });
        btnRow.addView(saveBtn);

        form.addView(btnRow);
        return form;
    }

    private TextView makeLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(palette.textSecondary);
        tv.setPadding(0, 12, 0, 4);
        return tv;
    }

    private Spinner makeSpinner(String[] items) {
        Spinner sp = new Spinner(this);
        sp.setAdapter(ThemeHelper.makeSpinnerAdapter(this, Arrays.asList(items), palette));
        return sp;
    }
}
