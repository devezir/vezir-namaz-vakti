package com.vezir.namazvakti.ui.settings;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.ViewMode;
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

        final CheckBox extraCheck = new CheckBox(this);
        extraCheck.setText("Ek Vakitleri Göster (İşrak, Duha, Zeval, Teheccüd, Hicri)");
        extraCheck.setChecked(prefs.isShowExtraTimes());
        extraCheck.setPadding(0, 24, 0, 24);
        root.addView(extraCheck);

        TextView locTitle = new TextView(this);
        locTitle.setText("Manuel İl / İlçe & Diyanet İlçe Kodu");
        locTitle.setTextSize(16);
        locTitle.setTypeface(null, Typeface.BOLD);
        locTitle.setPadding(0, 8, 0, 12);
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
                prefs.setShowExtraTimes(extraCheck.isChecked());
                prefs.setSelectedDistrict(
                        districtIdEdit.getText().toString().trim(),
                        cityEdit.getText().toString().trim(),
                        districtEdit.getText().toString().trim()
                );
                Toast.makeText(SettingsActivity.this, "Ayarlar kaydedildi.", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
        root.addView(saveBtn);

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
