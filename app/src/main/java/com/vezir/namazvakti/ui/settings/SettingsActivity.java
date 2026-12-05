package com.vezir.namazvakti.ui.settings;

import android.app.Activity;
import android.os.Bundle;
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

/**
 * Ayarlar ekrani: Gorunum modu, Ek vakitler (Evet/Hayir) ve manuel il/ilce secimi.
 */
public class SettingsActivity extends Activity {

    private AppPrefs prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Ayarlar");
        prefs = new AppPrefs(this);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        TextView modeTitle = new TextView(this);
        modeTitle.setText("Vakit Gorunum Modu");
        modeTitle.setTextSize(16);
        root.addView(modeTitle);

        final RadioGroup modeGroup = new RadioGroup(this);
        final RadioButton rbComp = new RadioButton(this);
        rbComp.setText("Ikisi Birden (Matematiksel + Diyanet Fark)");
        final RadioButton rbMath = new RadioButton(this);
        rbMath.setText("Sadece Matematiksel (MWL 18/17)");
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
        extraCheck.setText("Ek Vakitleri Goster (Israk, Duha, Zeval, Teheccud, Hicri)");
        extraCheck.setChecked(prefs.isShowExtraTimes());
        extraCheck.setPadding(0, 24, 0, 24);
        root.addView(extraCheck);

        TextView locTitle = new TextView(this);
        locTitle.setText("Manuel Il / Ilce & Diyanet Ilce Kodu");
        locTitle.setTextSize(16);
        root.addView(locTitle);

        LocationCoord saved = prefs.getSavedLocation(3.0);
        final EditText cityEdit = new EditText(this);
        cityEdit.setHint("Il (or. Istanbul)");
        cityEdit.setText(saved.getCityName());
        root.addView(cityEdit);

        final EditText districtEdit = new EditText(this);
        districtEdit.setHint("Ilce (or. Fatih)");
        districtEdit.setText(saved.getDistrictName());
        root.addView(districtEdit);

        final EditText districtIdEdit = new EditText(this);
        districtIdEdit.setHint("Diyanet Ilce ID (or. 9541)");
        districtIdEdit.setText(prefs.getSelectedDistrictId());
        root.addView(districtIdEdit);

        Button saveBtn = new Button(this);
        saveBtn.setText("Kaydet");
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
}
