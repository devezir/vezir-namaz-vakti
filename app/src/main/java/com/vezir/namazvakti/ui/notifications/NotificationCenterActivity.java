package com.vezir.namazvakti.ui.notifications;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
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
import com.vezir.namazvakti.platform.receiver.BootCompletedReceiver;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;
import java.util.List;
import java.util.UUID;

/**
 * Kural tabanli Bildirim ve Alarm Merkezi.
 * Varsayilan olarak 0 kural ile baslar; kullanici istedigi kadar kural ekleyebilir.
 */
public class NotificationCenterActivity extends Activity {

    private NotificationRuleStore store;
    private LinearLayout listContainer;
    private Button quickStartBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Bildirim & Alarm Merkezi");
        store = new NotificationRuleStore(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F5F6F8"));
        UiInsetsHelper.applySystemBarInsets(scroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        Button addBtn = new Button(this);
        addBtn.setText("+ Yeni Bildirim / Alarm Kuralı Ekle");
        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddRuleDialog();
            }
        });
        root.addView(addBtn);

        quickStartBtn = new Button(this);
        quickStartBtn.setText("Hızlı Başlangıç: 6 Vakit Tam Vaktinde Bildirim Ekle");
        quickStartBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.addQuickStartSixPrayers();
                BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                Toast.makeText(NotificationCenterActivity.this,
                        "6 vakit için standart bildirim kuralları eklendi.", Toast.LENGTH_SHORT).show();
                renderRules();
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
        renderRules();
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
            empty.setTextColor(Color.parseColor("#475569"));
            empty.setBackgroundColor(Color.WHITE);
            empty.setPadding(24, 24, 24, 24);
            listContainer.addView(empty);
            return;
        }

        for (final NotificationRule rule : rules) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundColor(Color.WHITE);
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
            title.setTextColor(rule.isEnabled() ? Color.parseColor("#111827") : Color.parseColor("#94A3B8"));
            card.addView(title);

            TextView sub = new TextView(this);
            sub.setText("Günler: " + rule.getDayFilter().label);
            sub.setTextSize(13);
            sub.setTextColor(Color.parseColor("#64748B"));
            sub.setPadding(0, 4, 0, 10);
            card.addView(sub);

            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);

            CheckBox activeCb = new CheckBox(this);
            activeCb.setText("Aktif");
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

            Button delBtn = new Button(this);
            delBtn.setText("Sil");
            delBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.deleteRule(rule.getId());
                    BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                    renderRules();
                }
            });
            actions.addView(delBtn);

            card.addView(actions);
            listContainer.addView(card);
        }
    }

    private void showAddRuleDialog() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(40, 24, 40, 16);

        final NotificationRule.RuleTarget[] targets = NotificationRule.RuleTarget.values();
        String[] targetLabels = new String[targets.length];
        for (int i = 0; i < targets.length; i++) {
            targetLabels[i] = targets[i].isExtra ? "· " + targets[i].label : targets[i].label;
        }
        form.addView(makeLabel("Referans Vakit"));
        final Spinner targetSp = makeSpinner(targetLabels);
        form.addView(targetSp);

        final NotificationRule.TimingDirection[] timings = NotificationRule.TimingDirection.values();
        String[] timingLabels = new String[timings.length];
        for (int i = 0; i < timings.length; i++) {
            timingLabels[i] = timings[i].label;
        }
        form.addView(makeLabel("Zamanlama"));
        final Spinner timingSp = makeSpinner(timingLabels);
        form.addView(timingSp);

        form.addView(makeLabel("Dakika Farkı (1 – 180 dk)"));
        final EditText offsetEdit = new EditText(this);
        offsetEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        offsetEdit.setText("10");
        offsetEdit.setEnabled(false);
        form.addView(offsetEdit);

        timingSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                offsetEdit.setEnabled(timings[position] != NotificationRule.TimingDirection.EXACT);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        final NotificationRule.AlertType[] alerts = NotificationRule.AlertType.values();
        String[] alertLabels = new String[alerts.length];
        for (int i = 0; i < alerts.length; i++) {
            alertLabels[i] = alerts[i].label;
        }
        form.addView(makeLabel("Uyarı Türü"));
        final Spinner alertSp = makeSpinner(alertLabels);
        alertSp.setSelection(1);
        form.addView(alertSp);

        final NotificationRule.DayFilter[] days = NotificationRule.DayFilter.values();
        String[] dayLabels = new String[days.length];
        for (int i = 0; i < days.length; i++) {
            dayLabels[i] = days[i].label;
        }
        form.addView(makeLabel("Günler"));
        final Spinner daySp = makeSpinner(dayLabels);
        form.addView(daySp);

        new AlertDialog.Builder(this)
                .setTitle("Yeni Bildirim / Alarm Kuralı")
                .setView(form)
                .setPositiveButton("Ekle", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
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

                        store.addRule(new NotificationRule(
                                UUID.randomUUID().toString(),
                                target, timing, offset, alert, day, true
                        ));
                        BootCompletedReceiver.scheduleNextPrayerAlarm(NotificationCenterActivity.this);
                        renderRules();
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private TextView makeLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#334155"));
        tv.setPadding(0, 12, 0, 4);
        return tv;
    }

    private Spinner makeSpinner(String[] items) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, items
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(adapter);
        return sp;
    }
}
