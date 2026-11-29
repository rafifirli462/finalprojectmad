package com.example.finalproject;

import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

public class DamageCalcActivity extends AppCompatActivity {

        // Urutan kolom (indeks dipakai saat menghitung)
        private static final String[] LABELS = {
                "Level penyerang",              // 0
                "Scaling Stat (mis. ATK)",      // 1
                "Skill Multiplier (%)",         // 2
                "Extra DMG",                    // 3
                "DMG Bonus (%)",                // 4
                "CRIT DMG (%)",                 // 5
                "Enemy DEF",                    // 6
                "DEF Reduction (%)",            // 7
                "DEF Ignore (%)",               // 8
                "Enemy RES (%)",                // 9
                "RES PEN (%)",                  // 10
                "Vulnerability (%)",            // 11
                "DMG Mitigation (%)"            // 12
        };

        private TextInputEditText[] fields = new TextInputEditText[LABELS.length];
        private CheckBox cbCrit, cbBroken;
        private TextView tvResult;

        @Override
        protected void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);
                setContentView(R.layout.activity_damage_calc);

                LinearLayout container = findViewById(R.id.inputContainer);
                cbCrit = findViewById(R.id.cbCrit);
                cbBroken = findViewById(R.id.cbBroken);
                tvResult = findViewById(R.id.tvResult);
                Button btnCalc = findViewById(R.id.btnCalc);
                Button btnReset = findViewById(R.id.btnReset);
                Button btnBack = findViewById(R.id.btnBack);

                buildFields(container);

                btnCalc.setOnClickListener(v -> calculate());
                btnReset.setOnClickListener(v -> reset());
                btnBack.setOnClickListener(v -> finish());
        }

        private void buildFields(LinearLayout container) {
                int margin = (int) (8 * getResources().getDisplayMetrics().density);

                for (int i = 0; i < LABELS.length; i++) {
                        TextInputLayout til = new TextInputLayout(this);
                        til.setHint(LABELS[i]);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.bottomMargin = margin;
                        til.setLayoutParams(lp);

                        TextInputEditText et = new TextInputEditText(til.getContext());
                        et.setInputType(InputType.TYPE_CLASS_NUMBER
                                | InputType.TYPE_NUMBER_FLAG_DECIMAL
                                | InputType.TYPE_NUMBER_FLAG_SIGNED);
                        et.setTextColor(Color.WHITE);
                        til.addView(et, new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                        fields[i] = et;
                        container.addView(til);
                }
        }

        // Ambil angka dari kolom; kosong atau tidak valid dianggap 0
        private double value(int index) {
                String s = fields[index].getText().toString().trim().replace(',', '.');
                if (s.isEmpty() || s.equals("-") || s.equals(".")) return 0;
                try {
                        return Double.parseDouble(s);
                } catch (NumberFormatException e) {
                        return 0;
                }
        }

        private void calculate() {
                // Dua kolom ini wajib diisi
                if (fields[1].getText().toString().trim().isEmpty()) {
                        fields[1].setError("Wajib diisi");
                        return;
                }
                if (fields[2].getText().toString().trim().isEmpty()) {
                        fields[2].setError("Wajib diisi");
                        return;
                }

                double level = value(0);
                double scaling = value(1);
                double skillMult = value(2) / 100.0;
                double extra = value(3);
                double dmgBonus = value(4) / 100.0;
                double critDmg = value(5) / 100.0;
                double enemyDef = value(6);
                double defReduction = value(7) / 100.0;
                double defIgnore = value(8) / 100.0;
                double enemyRes = value(9) / 100.0;
                double resPen = value(10) / 100.0;
                double vulnerability = value(11) / 100.0;
                double mitigation = value(12) / 100.0;

                // Bagian-bagian rumus
                double baseDmg = scaling * skillMult + extra;
                double bonusMult = 1 + dmgBonus;
                double critMult = cbCrit.isChecked() ? 1 + critDmg : 1;

                double effectiveDef = Math.max(0, enemyDef * (1 - defReduction) * (1 - defIgnore));
                double attackerTerm = 200 + 10 * level;
                double denominator = attackerTerm + effectiveDef;
                if (denominator <= 0) {
                        Toast.makeText(this, "Level penyerang tidak valid", Toast.LENGTH_SHORT).show();
                        return;
                }
                double defMult = attackerTerm / denominator;

                double resMult = 1 - (enemyRes - resPen);
                double vulnMult = 1 + vulnerability;
                double mitigationMult = 1 - mitigation;
                double brokenMult = cbBroken.isChecked() ? 1.0 : 0.9;

                double finalDmg = baseDmg * bonusMult * critMult * defMult
                        * resMult * vulnMult * mitigationMult * brokenMult;

                String result = String.format(Locale.US,
                        "Base DMG: %,.2f\n"
                                + "× DMG Bonus: %.3f\n"
                                + "× CRIT: %.3f\n"
                                + "× DEF: %.3f (Effective DEF %,.2f)\n"
                                + "× RES: %.3f\n"
                                + "× Vulnerability: %.3f\n"
                                + "× Mitigation: %.3f\n"
                                + "× Broken: %.1f\n"
                                + "──────────────\n"
                                + "Final DMG: %,.2f",
                        baseDmg, bonusMult, critMult, defMult, effectiveDef,
                        resMult, vulnMult, mitigationMult, brokenMult, finalDmg);

                tvResult.setText(result);
                tvResult.setVisibility(View.VISIBLE);
        }

        private void reset() {
                for (TextInputEditText et : fields) {
                        et.setText("");
                        et.setError(null);
                }
                cbCrit.setChecked(false);
                cbBroken.setChecked(false);
                tvResult.setVisibility(View.GONE);
        }
}