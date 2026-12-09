package com.vezir.namazvakti.ui.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import com.vezir.namazvakti.BuildConfig;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.location.DistrictCatalog;
import com.vezir.namazvakti.domain.calc.ExtraTimesCalculator;
import com.vezir.namazvakti.domain.model.PrimarySource;
import com.vezir.namazvakti.domain.model.ViewMode;
import com.vezir.namazvakti.platform.update.UpdateChecker;
import com.vezir.namazvakti.platform.widget.WidgetUpdater;
import com.vezir.namazvakti.ui.common.ThemeHelper;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;
import java.util.List;

/**
 * Ayarlar ekranı: Görünüm modu, Ek vakitler (Evet/Hayır) ve manuel il/ilçe seçimi.
 */
public class SettingsActivity extends Activity {

    private AppPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        setTitle("Ayarlar");
        prefs = new AppPrefs(this);

        final ThemeHelper.Palette pal = ThemeHelper.getPalette(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(pal.pageBg);
        UiInsetsHelper.applySystemBarInsets(scroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        TextView modeTitle = makeSectionTitle("Vakit Görünüm Modu", pal);
        modeTitle.setPadding(0, 0, 0, 8);
        root.addView(modeTitle);

        final RadioGroup modeGroup = new RadioGroup(this);
        final RadioButton rbComp = makeRadio("İkisi Birden (Matematiksel + Diyanet Fark)", pal);
        final RadioButton rbMath = makeRadio("Sadece Matematiksel (MWL 18°/17°)", pal);
        final RadioButton rbDiy = makeRadio("Sadece Diyanet", pal);

        modeGroup.addView(rbComp);
        modeGroup.addView(rbMath);
        modeGroup.addView(rbDiy);

        ViewMode current = prefs.getViewMode();
        if (current == ViewMode.MATHEMATICAL_ONLY) {
            rbMath.setChecked(true);
        } else if (current == ViewMode.DIYANET_ONLY) {
            rbDiy.setChecked(true);
        } else {
            rbComp.setChecked(true);
        }
        root.addView(modeGroup);

        TextView primaryTitle = makeSectionTitle("Esas Alınacak Kaynak (Geri Sayım, Alarmlar, Ezanlar)", pal);
        primaryTitle.setTextSize(15);
        primaryTitle.setPadding(0, 20, 0, 6);
        root.addView(primaryTitle);

        final RadioGroup primaryGroup = new RadioGroup(this);
        final RadioButton rbPrimaryDiy = makeRadio("Diyanet (varsa Diyanet, yoksa Matematiksel)", pal);
        final RadioButton rbPrimaryMath = makeRadio("Matematiksel (MWL 18°/17°)", pal);
        primaryGroup.addView(rbPrimaryDiy);
        primaryGroup.addView(rbPrimaryMath);

        if (prefs.getPrimarySource() == PrimarySource.MATHEMATICAL) {
            rbPrimaryMath.setChecked(true);
        } else {
            rbPrimaryDiy.setChecked(true);
        }
        root.addView(primaryGroup);

        final Runnable syncPrimaryLock = new Runnable() {
            @Override
            public void run() {
                boolean isComp = rbComp.isChecked();
                if (rbMath.isChecked()) {
                    rbPrimaryMath.setChecked(true);
                } else if (rbDiy.isChecked()) {
                    rbPrimaryDiy.setChecked(true);
                }
                rbPrimaryDiy.setEnabled(isComp);
                rbPrimaryMath.setEnabled(isComp);
            }
        };
        syncPrimaryLock.run();

        modeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                syncPrimaryLock.run();
            }
        });

        final CheckBox extraCheck = new CheckBox(this);
        extraCheck.setText("Ek Vakitleri Göster");
        ThemeHelper.styleCheckBox(extraCheck, pal);
        extraCheck.setChecked(prefs.isShowExtraTimes());
        extraCheck.setPadding(0, 24, 0, 8);
        root.addView(extraCheck);

        final LinearLayout extraSubContainer = new LinearLayout(this);
        extraSubContainer.setOrientation(LinearLayout.VERTICAL);
        extraSubContainer.setPadding(48, 0, 0, 16);
        final AppPrefs.ExtraItem[] extraItems = AppPrefs.ExtraItem.values();
        final CheckBox[] extraItemChecks = new CheckBox[extraItems.length];
        final CheckBox[] extraInlineChecks = new CheckBox[extraItems.length];
        for (int i = 0; i < extraItems.length; i++) {
            final AppPrefs.ExtraItem item = extraItems[i];
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, 4, 0, 4);

            final CheckBox cb = new CheckBox(this);
            cb.setText(item.label);
            ThemeHelper.styleCheckBox(cb, pal);
            cb.setChecked(prefs.isExtraItemEnabled(item));
            cb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            extraItemChecks[i] = cb;
            row.addView(cb);

            if (item.timeBased) {
                final CheckBox inlineCb = new CheckBox(this);
                inlineCb.setText("Ana listede");
                inlineCb.setTextSize(12);
                ThemeHelper.styleCheckBox(inlineCb, pal);
                inlineCb.setChecked(prefs.isExtraItemInline(item));
                inlineCb.setEnabled(cb.isChecked());
                extraInlineChecks[i] = inlineCb;
                row.addView(inlineCb);

                cb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                        inlineCb.setEnabled(isChecked);
                    }
                });
            }
            extraSubContainer.addView(row);
        }
        extraSubContainer.setVisibility(extraCheck.isChecked() ? View.VISIBLE : View.GONE);
        root.addView(extraSubContainer);

        extraCheck.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                extraSubContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            }
        });

        TextView locModeTitle = makeSectionTitle("Diyanet İlçe Seçim Modu", pal);
        locModeTitle.setPadding(0, 8, 0, 2);
        root.addView(locModeTitle);

        TextView locNote = new TextView(this);
        locNote.setText("Matematiksel hesap her zaman cihazın yaklaşık konumunu kullanır.");
        locNote.setTextSize(12);
        locNote.setTextColor(pal.textSecondary);
        locNote.setPadding(0, 0, 0, 6);
        root.addView(locNote);

        final RadioGroup locModeGroup = new RadioGroup(this);
        final RadioButton rbLocAuto = makeRadio("Otomatik (Yaklaşık Konumdan İlçe Eşleştir)", pal);
        final RadioButton rbLocManual = makeRadio("Manuel (Aşağıdaki İl / İlçe)", pal);
        locModeGroup.addView(rbLocAuto);
        locModeGroup.addView(rbLocManual);
        if (prefs.isAutoLocation()) {
            rbLocAuto.setChecked(true);
        } else {
            rbLocManual.setChecked(true);
        }
        root.addView(locModeGroup);

        TextView locTitle = makeSectionTitle("Manuel İl / İlçe Seçimi (Çevrimdışı)", pal);
        locTitle.setPadding(0, 16, 0, 8);
        root.addView(locTitle);

        final List<DistrictCatalog.CityEntry> cities = DistrictCatalog.getCities(this);
        String currentDistrictId = prefs.getSelectedDistrictId();
        int initialCityIdx = 0;
        int initialDistIdx = 0;
        for (int i = 0; i < cities.size(); i++) {
            List<DistrictCatalog.DistrictEntry> dList = cities.get(i).districts;
            for (int j = 0; j < dList.size(); j++) {
                if (dList.get(j).id.equals(currentDistrictId)) {
                    initialCityIdx = i;
                    initialDistIdx = j;
                    break;
                }
            }
        }

        addFieldLabel(root, "İl", pal);
        final Spinner citySpinner = new Spinner(this);
        citySpinner.setAdapter(ThemeHelper.makeSpinnerAdapter(this, cities, pal));
        if (!cities.isEmpty()) {
            citySpinner.setSelection(initialCityIdx);
        }
        root.addView(citySpinner);

        addFieldLabel(root, "İlçe", pal);
        final Spinner districtSpinner = new Spinner(this);
        root.addView(districtSpinner);

        final TextView selectedCodeLabel = new TextView(this);
        selectedCodeLabel.setTextSize(12);
        selectedCodeLabel.setTextColor(pal.textSecondary);
        selectedCodeLabel.setPadding(0, 6, 0, 12);
        root.addView(selectedCodeLabel);

        final int initDistSelection = initialDistIdx;
        final boolean[] firstCityBind = {true};
        citySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position < 0 || position >= cities.size()) {
                    return;
                }
                List<DistrictCatalog.DistrictEntry> dList = cities.get(position).districts;
                districtSpinner.setAdapter(ThemeHelper.makeSpinnerAdapter(SettingsActivity.this, dList, pal));
                if (firstCityBind[0]) {
                    firstCityBind[0] = false;
                    if (initDistSelection >= 0 && initDistSelection < dList.size()) {
                        districtSpinner.setSelection(initDistSelection);
                    }
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        districtSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Object item = districtSpinner.getSelectedItem();
                if (item instanceof DistrictCatalog.DistrictEntry) {
                    selectedCodeLabel.setText("Seçili Diyanet İlçe Kodu: " + ((DistrictCatalog.DistrictEntry) item).id);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        TextView themeTitle = makeSectionTitle("Uygulama Teması", pal);
        themeTitle.setPadding(0, 12, 0, 6);
        root.addView(themeTitle);

        final RadioGroup themeGroup = new RadioGroup(this);
        final AppPrefs.ThemeMode[] themeModes = AppPrefs.ThemeMode.values();
        final RadioButton[] themeButtons = new RadioButton[themeModes.length];
        AppPrefs.ThemeMode currentTheme = prefs.getThemeMode();
        for (int i = 0; i < themeModes.length; i++) {
            RadioButton rb = makeRadio(themeModes[i].label, pal);
            themeButtons[i] = rb;
            themeGroup.addView(rb);
            if (themeModes[i] == currentTheme) {
                rb.setChecked(true);
            }
        }
        themeGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                for (int i = 0; i < themeButtons.length; i++) {
                    if (themeButtons[i].getId() == checkedId && themeModes[i] != prefs.getThemeMode()) {
                        prefs.setThemeMode(themeModes[i]);
                        recreate();
                        break;
                    }
                }
            }
        });
        root.addView(themeGroup);

        TextView widgetThemeTitle = makeSectionTitle("Ana Ekran Aracı (Widget) Arka Planı", pal);
        widgetThemeTitle.setPadding(0, 12, 0, 6);
        root.addView(widgetThemeTitle);

        final RadioGroup widgetThemeGroup = new RadioGroup(this);
        final AppPrefs.WidgetTheme[] widgetThemes = AppPrefs.WidgetTheme.values();
        final RadioButton[] widgetThemeButtons = new RadioButton[widgetThemes.length];
        AppPrefs.WidgetTheme currentWidgetTheme = prefs.getWidgetTheme();
        for (int i = 0; i < widgetThemes.length; i++) {
            RadioButton rb = makeRadio(widgetThemes[i].label, pal);
            widgetThemeButtons[i] = rb;
            widgetThemeGroup.addView(rb);
            if (widgetThemes[i] == currentWidgetTheme) {
                rb.setChecked(true);
            }
        }
        root.addView(widgetThemeGroup);

        TextView zevalTitle = makeSectionTitle("Zeval (Öğle Kerahati) Süresi", pal);
        zevalTitle.setPadding(0, 12, 0, 6);
        root.addView(zevalTitle);

        final RadioGroup zevalGroup = new RadioGroup(this);
        final RadioButton rbZeval45 = makeRadio("45 dk (İhtiyatlı — Varsayılan)", pal);
        final RadioButton rbZeval10 = makeRadio("10 dk (Diyanet Resmi Görüşü)", pal);
        zevalGroup.addView(rbZeval45);
        zevalGroup.addView(rbZeval10);
        if (prefs.getZevalOffsetMinutes() == 10) {
            rbZeval10.setChecked(true);
        } else {
            rbZeval45.setChecked(true);
        }
        root.addView(zevalGroup);

        TextView teheccudTitle = makeSectionTitle("Teheccüd Hesaplama Yöntemi", pal);
        teheccudTitle.setPadding(0, 12, 0, 6);
        root.addView(teheccudTitle);

        final RadioGroup teheccudGroup = new RadioGroup(this);
        final ExtraTimesCalculator.TeheccudMethod[] teheccudMethods =
                ExtraTimesCalculator.TeheccudMethod.values();
        final RadioButton[] teheccudButtons = new RadioButton[teheccudMethods.length];
        ExtraTimesCalculator.TeheccudMethod currentTeheccud = prefs.getTeheccudMethod();
        for (int i = 0; i < teheccudMethods.length; i++) {
            RadioButton rb = makeRadio(teheccudMethods[i].label, pal);
            teheccudButtons[i] = rb;
            teheccudGroup.addView(rb);
            if (teheccudMethods[i] == currentTeheccud) {
                rb.setChecked(true);
            }
        }
        root.addView(teheccudGroup);

        Button saveBtn = new Button(this);
        saveBtn.setText("Kaydet");
        ThemeHelper.styleButton(saveBtn, pal);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        btnLp.setMargins(0, 24, 0, 0);
        saveBtn.setLayoutParams(btnLp);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (rbMath.isChecked()) {
                    prefs.setViewMode(ViewMode.MATHEMATICAL_ONLY);
                } else if (rbDiy.isChecked()) {
                    prefs.setViewMode(ViewMode.DIYANET_ONLY);
                } else {
                    prefs.setViewMode(ViewMode.COMPARISON);
                }
                prefs.setPrimarySource(rbPrimaryMath.isChecked()
                        ? PrimarySource.MATHEMATICAL
                        : PrimarySource.DIYANET);
                prefs.setShowExtraTimes(extraCheck.isChecked());
                for (int i = 0; i < extraItems.length; i++) {
                    prefs.setExtraItemEnabled(extraItems[i], extraItemChecks[i].isChecked());
                    if (extraInlineChecks[i] != null) {
                        prefs.setExtraItemInline(extraItems[i], extraInlineChecks[i].isChecked());
                    }
                }

                boolean autoLoc = rbLocAuto.isChecked();
                prefs.setAutoLocation(autoLoc);

                String city = prefs.getSavedLocation(3.0).getCityName();
                String district = prefs.getSavedLocation(3.0).getDistrictName();
                String districtId = prefs.getSelectedDistrictId();
                Object selCity = citySpinner.getSelectedItem();
                Object selDist = districtSpinner.getSelectedItem();
                if (selCity instanceof DistrictCatalog.CityEntry) {
                    city = ((DistrictCatalog.CityEntry) selCity).name;
                }
                if (selDist instanceof DistrictCatalog.DistrictEntry) {
                    DistrictCatalog.DistrictEntry dEntry = (DistrictCatalog.DistrictEntry) selDist;
                    district = dEntry.name;
                    districtId = dEntry.id;
                }
                prefs.setSelectedDistrict(districtId, city, district);

                for (int i = 0; i < themeButtons.length; i++) {
                    if (themeButtons[i].isChecked()) {
                        prefs.setThemeMode(themeModes[i]);
                        break;
                    }
                }
                for (int i = 0; i < widgetThemeButtons.length; i++) {
                    if (widgetThemeButtons[i].isChecked()) {
                        prefs.setWidgetTheme(widgetThemes[i]);
                        break;
                    }
                }
                prefs.setZevalOffsetMinutes(rbZeval10.isChecked() ? 10 : 45);
                for (int i = 0; i < teheccudButtons.length; i++) {
                    if (teheccudButtons[i].isChecked()) {
                        prefs.setTeheccudMethod(teheccudMethods[i]);
                        break;
                    }
                }

                WidgetUpdater.updateAllWidgets(SettingsActivity.this);
                Toast.makeText(SettingsActivity.this, "Ayarlar kaydedildi.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(saveBtn);

        Button privacyBtn = new Button(this);
        privacyBtn.setText("Gizlilik Politikası");
        ThemeHelper.styleButton(privacyBtn, pal);
        LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        pLp.setMargins(0, 16, 0, 0);
        privacyBtn.setLayoutParams(pLp);
        privacyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/devezir/vezir-namaz-vakti/blob/main/PRIVACY_POLICY.md"));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(i);
                } catch (Exception ignored) {
                }
            }
        });
        root.addView(privacyBtn);

        if (UpdateChecker.isSelfUpdateEnabled()) {
            final Button updateBtn = new Button(this);
            updateBtn.setText("Güncellemeleri Kontrol Et (v" + BuildConfig.VERSION_NAME + ")");
            ThemeHelper.styleButton(updateBtn, pal);
            LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            uLp.setMargins(0, 16, 0, 0);
            updateBtn.setLayoutParams(uLp);
            updateBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    updateBtn.setEnabled(false);
                    updateBtn.setText("Kontrol ediliyor...");
                    new Thread(new Runnable() {
                        @Override
                        public void run() {
                            final UpdateChecker.UpdateResult res = UpdateChecker.checkLatest();
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    updateBtn.setEnabled(true);
                                    updateBtn.setText("Güncellemeleri Kontrol Et (v" + BuildConfig.VERSION_NAME + ")");
                                    if (res.updateAvailable) {
                                        new AlertDialog.Builder(SettingsActivity.this)
                                                .setTitle("Yeni Sürüm Bulundu")
                                                .setMessage(res.message)
                                                .setPositiveButton("İndir ve Güncelle", new DialogInterface.OnClickListener() {
                                                    @Override
                                                    public void onClick(DialogInterface dialog, int which) {
                                                        updateBtn.setEnabled(false);
                                                        updateBtn.setText("İndiriliyor... %0");
                                                        new Thread(new Runnable() {
                                                            @Override
                                                            public void run() {
                                                                UpdateChecker.downloadAndInstall(
                                                                        SettingsActivity.this,
                                                                        res.downloadUrl,
                                                                        new UpdateChecker.DownloadCallback() {
                                                                            @Override
                                                                            public void onProgress(final int percent) {
                                                                                runOnUiThread(new Runnable() {
                                                                                    @Override
                                                                                    public void run() {
                                                                                        updateBtn.setText("İndiriliyor... %" + percent);
                                                                                    }
                                                                                });
                                                                            }

                                                                            @Override
                                                                            public void onCompleted(final boolean success, final String message) {
                                                                                runOnUiThread(new Runnable() {
                                                                                    @Override
                                                                                    public void run() {
                                                                                        updateBtn.setEnabled(true);
                                                                                        updateBtn.setText("Güncellemeleri Kontrol Et (v" + BuildConfig.VERSION_NAME + ")");
                                                                                        Toast.makeText(SettingsActivity.this, message, Toast.LENGTH_LONG).show();
                                                                                    }
                                                                                });
                                                                            }
                                                                        }
                                                                );
                                                            }
                                                        }).start();
                                                    }
                                                })
                                                .setNegativeButton("Kapat", null)
                                                .show();
                                    } else {
                                        Toast.makeText(SettingsActivity.this, res.message, Toast.LENGTH_LONG).show();
                                    }
                                }
                            });
                        }
                    }).start();
                }
            });
            root.addView(updateBtn);
        }

        scroll.addView(root);
        setContentView(scroll);
    }

    private TextView makeSectionTitle(String text, ThemeHelper.Palette pal) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(pal.textPrimary);
        return tv;
    }

    private RadioButton makeRadio(String text, ThemeHelper.Palette pal) {
        RadioButton rb = new RadioButton(this);
        rb.setText(text);
        ThemeHelper.styleRadioButton(rb, pal);
        return rb;
    }

    private void addFieldLabel(LinearLayout root, String label, ThemeHelper.Palette pal) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(pal.textSecondary);
        tv.setPadding(0, 12, 0, 2);
        root.addView(tv);
    }
}
