package com.vezir.namazvakti.ui.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.vezir.namazvakti.BuildConfig;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.location.TurkishCities;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrimarySource;
import com.vezir.namazvakti.domain.model.ViewMode;
import com.vezir.namazvakti.platform.update.UpdateChecker;
import com.vezir.namazvakti.platform.widget.WidgetUpdater;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;

/**
 * Ayarlar ekranı: Görünüm modu, Ek vakitler (Evet/Hayır) ve manuel il/ilçe seçimi.
 */
public class SettingsActivity extends Activity {

    private AppPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Ayarlar");
        prefs = new AppPrefs(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F5F6F8"));
        UiInsetsHelper.applySystemBarInsets(scroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        TextView modeTitle = new TextView(this);
        modeTitle.setText("Vakit Görünüm Modu");
        modeTitle.setTextSize(16);
        modeTitle.setTypeface(null, Typeface.BOLD);
        modeTitle.setPadding(0, 0, 0, 8);
        root.addView(modeTitle);

        final RadioGroup modeGroup = new RadioGroup(this);
        final RadioButton rbComp = new RadioButton(this);
        rbComp.setText("İkisi Birden (Matematiksel + Diyanet Fark)");
        final RadioButton rbMath = new RadioButton(this);
        rbMath.setText("Sadece Matematiksel (MWL 18°/17°)");
        final RadioButton rbDiy = new RadioButton(this);
        rbDiy.setText("Sadece Diyanet");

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

        TextView primaryTitle = new TextView(this);
        primaryTitle.setText("Esas Alınacak Kaynak (Geri Sayım, Alarmlar, Ezanlar)");
        primaryTitle.setTextSize(15);
        primaryTitle.setTypeface(null, Typeface.BOLD);
        primaryTitle.setPadding(0, 20, 0, 6);
        root.addView(primaryTitle);

        final RadioGroup primaryGroup = new RadioGroup(this);
        final RadioButton rbPrimaryDiy = new RadioButton(this);
        rbPrimaryDiy.setText("Diyanet (varsa Diyanet, yoksa Matematiksel)");
        final RadioButton rbPrimaryMath = new RadioButton(this);
        rbPrimaryMath.setText("Matematiksel (MWL 18°/17°)");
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
            cb.setChecked(prefs.isExtraItemEnabled(item));
            cb.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            extraItemChecks[i] = cb;
            row.addView(cb);

            if (item.timeBased) {
                final CheckBox inlineCb = new CheckBox(this);
                inlineCb.setText("Ana listede");
                inlineCb.setTextSize(12);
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

        TextView locModeTitle = new TextView(this);
        locModeTitle.setText("Konum Modu");
        locModeTitle.setTextSize(16);
        locModeTitle.setTypeface(null, Typeface.BOLD);
        locModeTitle.setPadding(0, 8, 0, 6);
        root.addView(locModeTitle);

        final RadioGroup locModeGroup = new RadioGroup(this);
        final RadioButton rbLocAuto = new RadioButton(this);
        rbLocAuto.setText("Otomatik (Yaklaşık Konum + Otomatik İlçe)");
        final RadioButton rbLocManual = new RadioButton(this);
        rbLocManual.setText("Manuel (Aşağıdaki İl / İlçe)");
        locModeGroup.addView(rbLocAuto);
        locModeGroup.addView(rbLocManual);
        if (prefs.isAutoLocation()) {
            rbLocAuto.setChecked(true);
        } else {
            rbLocManual.setChecked(true);
        }
        root.addView(locModeGroup);

        TextView locTitle = new TextView(this);
        locTitle.setText("Manuel İl / İlçe & Diyanet İlçe Kodu");
        locTitle.setTextSize(16);
        locTitle.setTypeface(null, Typeface.BOLD);
        locTitle.setPadding(0, 16, 0, 8);
        root.addView(locTitle);

        LocationCoord saved = prefs.getSavedLocation(3.0);

        addFieldLabel(root, "İl");
        final EditText cityEdit = new EditText(this);
        cityEdit.setHint("Örn: İstanbul");
        cityEdit.setText(saved.getCityName());
        root.addView(cityEdit);

        addFieldLabel(root, "İlçe");
        final EditText districtEdit = new EditText(this);
        districtEdit.setHint("Örn: Fatih");
        districtEdit.setText(saved.getDistrictName());
        root.addView(districtEdit);

        addFieldLabel(root, "Diyanet İlçe Kodu (Örn: İstanbul/Merkez = 9541)");
        final EditText districtIdEdit = new EditText(this);
        districtIdEdit.setHint("Örn: 9541");
        districtIdEdit.setInputType(InputType.TYPE_CLASS_NUMBER);
        districtIdEdit.setText(prefs.getSelectedDistrictId());
        root.addView(districtIdEdit);

        Button saveBtn = new Button(this);
        saveBtn.setText("Kaydet");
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

                String city = cityEdit.getText().toString().trim();
                String district = districtEdit.getText().toString().trim();
                String districtId = districtIdEdit.getText().toString().trim();
                prefs.setSelectedDistrict(districtId, city, district);

                if (!autoLoc) {
                    TurkishCities.LatLon cityCoord = TurkishCities.findCoord(city);
                    if (cityCoord != null) {
                        prefs.saveLocation(cityCoord.lat, cityCoord.lon);
                    }
                }
                WidgetUpdater.updateAllWidgets(SettingsActivity.this);
                Toast.makeText(SettingsActivity.this, "Ayarlar kaydedildi.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(saveBtn);

        if (UpdateChecker.isSelfUpdateEnabled()) {
            final Button updateBtn = new Button(this);
            updateBtn.setText("Güncellemeleri Kontrol Et (v" + BuildConfig.VERSION_NAME + ")");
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

    private void addFieldLabel(LinearLayout root, String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(Color.parseColor("#334155"));
        tv.setPadding(0, 12, 0, 2);
        root.addView(tv);
    }
}
