package com.example.data.db

import com.example.data.model.DifficultyTier
import com.example.data.model.ParsedModulePayload
import com.example.data.model.ParsedQuestionPayload
import com.example.data.model.ParsedSectionPayload

object SampleModuleSeeder {

    fun buildSampleModulePayload(): ParsedModulePayload {
        val sections = listOf(
            ParsedSectionPayload(
                sectionOrder = 1,
                title = "Proximal Tubule Bicarbonate Reclamation & Carbonic Anhydrase",
                highYieldNotes = listOf(
                    "80–85% of filtered HCO3- is reclaimed in the proximal convoluted tubule (PCT) via apical NHE3 (Na+/H+ exchanger) coupled to luminal carbonic anhydrase IV (CA-IV).",
                    "Secreted H+ combines with filtered HCO3- to form H2CO3, which dehydrates into CO2 + H2O; CO2 diffuses across the apical membrane and rehydrates via cytosolic CA-II.",
                    "Basolateral NBCe1 (Na+/3HCO3- cotransporter) returns regenerated HCO3- to the peritubular capillaries, maintaining electrogenic sodium coupling.",
                    "Because each secreted H+ merely reclaims one filtered HCO3-, PCT reclamation prevents bicarbonate wasting but does NOT generate net new bicarbonate.",
                    "Acetazolamide inhibits both luminal CA-IV and cytosolic CA-II, causing bicarbonaturia, alkaline urine (pH > 7.5 initially), and a hyperchloremic normal anion gap metabolic acidosis (NAGMA)."
                ),
                keyMechanismsOrTerms = listOf(
                    "Apical NHE3",
                    "Luminal CA-IV & Cytosolic CA-II",
                    "Basolateral NBCe1",
                    "Acetazolamide Bicarbonaturia",
                    "Proximal (Type 2) RTA"
                )
            ),
            ParsedSectionPayload(
                sectionOrder = 2,
                title = "Distal Acidification, Ammoniagenesis & Renal Tubular Acidosis",
                highYieldNotes = listOf(
                    "Net acid excretion (NAE = U_NH4+ + U_titratable_acid - U_HCO3-) occurs primarily in the collecting duct via alpha-intercalated cells using apical H+-ATPase and H+/K+-ATPase.",
                    "Every H+ trapped in the lumen by HPO4(2-) (titratable acid) or NH3 (forming impermeable NH4+) generates one brand-new HCO3- returned to plasma via basolateral AE1 (Cl-/HCO3- exchanger).",
                    "In chronic metabolic acidosis, PCT glutamine metabolism upregulates NH4+ synthesis up to 10-fold, making ammoniagenesis the dominant adaptive defense against acid loads.",
                    "Type 1 (Distal) RTA impairs alpha-intercalated H+ secretion: urine pH stays inappropriately > 5.5 despite severe acidemia, promoting hypocitraturia and calcium phosphate nephrolithiasis.",
                    "Type 4 RTA results from hypoaldosteronism or aldosterone resistance: hyperkalemia suppresses PCT ammoniagenesis, lowering urine NH4+ even though urine pH can still drop below 5.5."
                ),
                keyMechanismsOrTerms = listOf(
                    "Alpha-Intercalated H+-ATPase",
                    "Basolateral AE1 Exchanger",
                    "PCT Glutamine Ammoniagenesis",
                    "Urine Anion Gap (UAG)",
                    "Type 1 vs Type 4 RTA"
                )
            ),
            ParsedSectionPayload(
                sectionOrder = 3,
                title = "Winter's Formula, Anion Gap & Mixed Acid-Base Disorders",
                highYieldNotes = listOf(
                    "Albumin accounts for ~75% of unmeasured anions; adjust the serum anion gap upward by +2.5 mEq/L for every 1.0 g/dL drop in serum albumin below 4.0 g/dL.",
                    "Winter's Formula estimates appropriate respiratory compensation in metabolic acidosis: Expected PaCO2 = (1.5 × HCO3-) + 8 ± 2 mmHg. Measured PaCO2 above this range signals concomitant respiratory acidosis.",
                    "Delta-Delta ratio (Delta AG / Delta HCO3-) uncovers hidden second metabolic disorders in HAGMA: < 1 indicates concurrent NAGMA, while > 2 indicates concurrent metabolic alkalosis or pre-existing chronic respiratory acidosis.",
                    "Early salicylate toxicity directly stimulates the medullary respiratory center (primary respiratory alkalosis) before uncoupling oxidative phosphorylation to produce HAGMA—creating a classic mixed disorder.",
                    "In chronic diarrhea (extrarenal HCO3- loss with intact distal kidneys), abundant NH4Cl excretion drives the urine anion gap (UNa + UK - UCl) strongly negative."
                ),
                keyMechanismsOrTerms = listOf(
                    "Albumin-Corrected AG",
                    "Winter's Formula",
                    "Delta-Delta Ratio",
                    "Salicylate Mixed Disorder",
                    "Negative Urine Anion Gap"
                )
            )
        )

        val questions = listOf(
            // Section 1 Questions
            ParsedQuestionPayload(
                sectionOrder = 1,
                vignettePrompt = "A 29-year-old mountaineer takes acetazolamide for acute mountain sickness prophylaxis. After 4 days of continuous dosing, his serum HCO3- stabilizes at 17 mEq/L with a normal anion gap, and his spot urine pH is now 5.2 rather than 7.8. Which physiological change best explains why his urine pH became acidic despite continuing the drug?",
                options = listOf(
                    "Filtered bicarbonate load fell below the reduced proximal reabsorptive threshold, allowing intact distal H+ secretion to acidify the urine",
                    "Upregulation of luminal carbonic anhydrase IV in the proximal tubule completely overcame competitive drug inhibition",
                    "Aldosterone-mediated activation of collecting duct H+-ATPase caused secondary metabolic alkalosis",
                    "Loop of Henle NKCC2 cotransporters increased bicarbonate secretion into the medullary interstitium"
                ),
                correctOptionIndex = 0,
                coreExplanation = "Just like in Type 2 (Proximal) RTA, acetazolamide lowers the PCT reabsorptive threshold for HCO3-. Once serum HCO3- falls to a new steady state (~15–17 mEq/L), the smaller filtered HCO3- load can be reclaimed, leaving distal alpha-intercalated cells free to lower urine pH below 5.5.",
                distractorBreakdown = listOf(
                    "Correct: Lowered plasma HCO3- reduces filtered HCO3- below the blunted PCT ceiling, restoring distal acidification.",
                    "Wrong: CA-IV is not upregulated enough to abolish acetazolamide's effect; instead, the lowered filtered HCO3- load limits bicarbonaturia.",
                    "Wrong: Acetazolamide produces a self-limited metabolic acidosis, not metabolic alkalosis.",
                    "Wrong: NKCC2 reabsorbs Na+, K+, and 2Cl- and does not secrete HCO3- into the interstitium."
                )
            ),
            ParsedQuestionPayload(
                sectionOrder = 1,
                vignettePrompt = "A 34-year-old woman with Fanconi syndrome presents with glucosuria despite normal serum glucose, hypophosphatemia, aminoaciduria, and a serum HCO3- of 14 mEq/L. You initiate aggressive oral sodium bicarbonate therapy. Which downstream electrolyte complication is most likely to worsen abruptly after starting bicarbonate?",
                options = listOf(
                    "Severe hyperkalemia due to reduced aldosterone release",
                    "Worsening hypokalemia driven by increased distal Na+ and non-reabsorbable HCO3- delivery",
                    "Hypercalcemia from enhanced proximal tubular calcium reabsorption",
                    "Respiratory alkalosis caused by direct stimulation of carotid chemoreceptors"
                ),
                correctOptionIndex = 1,
                coreExplanation = "In proximal (Type 2) RTA, raising plasma HCO3- above the impaired PCT threshold floods the distal nephron with Na+ and poorly reabsorbable HCO3-. Increased distal Na+ uptake via ENaC creates a strongly lumen-negative electrical gradient that accelerates K+ secretion into the urine.",
                distractorBreakdown = listOf(
                    "Wrong: Bicarbonate loading in Type 2 RTA causes renal K+ wasting and hypokalemia, not hyperkalemia.",
                    "Correct: Distal delivery of NaHCO3 increases flow, aldosterone signaling, and lumen negativity, sharply worsening hypokalemia.",
                    "Wrong: Proximal tubular dysfunction impairs reabsorption rather than causing hypercalcemia.",
                    "Wrong: Correcting acidemia reduces ventilatory drive rather than triggering primary respiratory alkalosis."
                )
            ),
            // Section 2 Questions
            ParsedQuestionPayload(
                sectionOrder = 2,
                vignettePrompt = "A 61-year-old man with long-standing diabetic nephropathy has serum Na+ 138 mEq/L, K+ 6.1 mEq/L, Cl- 114 mEq/L, HCO3- 16 mEq/L, urine pH 5.1, and a positive urine anion gap (+18 mEq/L). Correcting his hyperkalemia alone with a potassium binder significantly improves his serum HCO3-. What is the direct cellular mechanism linking his hyperkalemia to his acidosis?",
                options = listOf(
                    "Hyperkalemia directly blocks alpha-intercalated apical H+-ATPase pumps in the collecting duct",
                    "Hyperkalemia inhibits proximal tubular glutamine metabolism and ammoniagenesis, limiting net acid excretion",
                    "Hyperkalemia stimulates basolateral NBCe1 in the PCT to export excess bicarbonate into the lumen",
                    "Hyperkalemia converts luminal NH4+ back into ammonia, trapping it inside proximal cells"
                ),
                correctOptionIndex = 1,
                coreExplanation = "In Type 4 RTA (hyporeninemic hypoaldosteronism), distal H+-ATPase can still lower urine pH < 5.5, but elevated extracellular K+ enters PCT cells in exchange for H+, raising intracellular pH and suppressing glutaminase-driven NH4+ synthesis—starving the collecting duct of ammonia buffer.",
                distractorBreakdown = listOf(
                    "Wrong: His urine pH of 5.1 proves distal H+-ATPase acidification is still intact; the defect is buffer (NH4+) availability.",
                    "Correct: Hyperkalemia directly suppresses PCT ammoniagenesis, explaining both the positive urine anion gap and the reversal upon lowering serum K+.",
                    "Wrong: Basolateral NBCe1 exports HCO3- into peritubular blood, never into the tubular lumen.",
                    "Wrong: Acidosis and hyperkalemia act via intracellular pH regulation of enzymes, not luminal reverse-conversion trapping."
                )
            ),
            ParsedQuestionPayload(
                sectionOrder = 2,
                vignettePrompt = "A 42-year-old woman with Sjögren syndrome develops recurrent bilateral calcium phosphate kidney stones. Labs show serum K+ 3.0 mEq/L, Cl- 113 mEq/L, HCO3- 15 mEq/L, serum albumin 4.0 g/dL, urine pH 6.8, and urine anion gap +24 mEq/L. Which pairing of urinary abnormalities directly precipitates her stone type?",
                options = listOf(
                    "Alkaline urine combined with hypocitraturia from enhanced proximal citrate reabsorption",
                    "Acidic urine combined with hypercitraturia from impaired proximal citrate uptake",
                    "Low urinary calcium combined with excessive urinary ammonium excretion",
                    "High urinary bicarbonate wasting combined with suppressed bone buffering"
                ),
                correctOptionIndex = 0,
                coreExplanation = "Sjögren syndrome is a classic cause of Type 1 (Distal) RTA. Chronic acidemia mobilizes bone calcium (hypercalciuria) and increases proximal tubular citrate reabsorption (hypocitraturia), while persistently alkaline urine (pH > 5.5) shifts phosphate to poorly soluble calcium phosphate salts.",
                distractorBreakdown = listOf(
                    "Correct: Alkaline urine favors calcium phosphate precipitation, and systemic acidosis depletes protective urinary citrate.",
                    "Wrong: Urine in Type 1 RTA is persistently alkaline (pH 6.8), and citrate excretion is low rather than high.",
                    "Wrong: Chronic acidemia increases bone resorption (hypercalciuria), and positive UAG reflects low urinary NH4+.",
                    "Wrong: Significant bicarbonate wasting characterizes Type 2 RTA, which rarely causes nephrocalcinosis because urinary citrate is relatively preserved."
                )
            ),
            // Section 3 Questions
            ParsedQuestionPayload(
                sectionOrder = 3,
                vignettePrompt = "A 54-year-old man with decompensated cirrhosis (serum albumin 2.0 g/dL) presents with sepsis. Labs show Na+ 136 mEq/L, Cl- 106 mEq/L, HCO3- 16 mEq/L, and ABG pH 7.26 with PaCO2 38 mmHg. What is the complete acid-base diagnosis?",
                options = listOf(
                    "Simple normal anion gap metabolic acidosis with appropriate respiratory compensation",
                    "High anion gap metabolic acidosis with concomitant primary respiratory acidosis",
                    "High anion gap metabolic acidosis with appropriate respiratory compensation",
                    "Primary respiratory acidosis with acute renal metabolic compensation"
                ),
                correctOptionIndex = 1,
                coreExplanation = "Uncorrected AG is 136 - (106 + 16) = 14, but correcting for albumin 2.0 g/dL adds 2.5 × (4.0 - 2.0) = +5, giving a true AG of 19 (HAGMA). By Winter's Formula, expected PaCO2 = (1.5 × 16) + 8 ± 2 = 30–34 mmHg; his measured PaCO2 of 38 mmHg is too high, confirming concurrent respiratory acidosis.",
                distractorBreakdown = listOf(
                    "Wrong: Failing to correct for hypoalbuminemia masks the elevated anion gap, and PaCO2 38 exceeds Winter's upper bound.",
                    "Correct: Albumin-corrected AG is 19 (HAGMA) and PaCO2 38 exceeds the expected 30–34 mmHg ceiling (concomitant respiratory acidosis).",
                    "Wrong: Expected PaCO2 for HCO3- of 16 is 32 ± 2 mmHg; 38 mmHg represents inadequate ventilation.",
                    "Wrong: Acute respiratory acidosis raises HCO3- slightly (~1 mEq/L per 10 mmHg PaCO2 rise) and cannot drop HCO3- to 16."
                )
            ),
            ParsedQuestionPayload(
                sectionOrder = 3,
                vignettePrompt = "A 24-year-old woman with type 1 diabetes and 3 days of intractable vomiting presents with Na+ 138 mEq/L, Cl- 86 mEq/L, HCO3- 22 mEq/L, albumin 4.0 g/dL, arterial pH 7.41, and PaCO2 36 mmHg. Why is her arterial pH deceptively near-normal despite severe diabetic ketoacidosis?",
                options = listOf(
                    "Hyperventilation fully normalized her pH via primary respiratory alkalosis",
                    "Gastric HCl loss generated a simultaneous metabolic alkalosis, yielding a Delta-Delta ratio well above 2",
                    "Renal bicarbonate reclamation completely neutralized all circulating beta-hydroxybutyrate",
                    "Hypochloremia artificially inflated her measured anion gap without true acid accumulation"
                ),
                correctOptionIndex = 1,
                coreExplanation = "Her AG is 138 - (86 + 22) = 30 (Delta AG = 30 - 12 = 18), yet her HCO3- only dropped by 2 mEq/L (Delta HCO3- = 24 - 22 = 2). A Delta-Delta ratio of 18/2 = 9 (> 2) proves a hidden concurrent metabolic alkalosis from vomiting HCl, pulling pH back toward 7.40.",
                distractorBreakdown = listOf(
                    "Wrong: Her PaCO2 of 36 mmHg is normal; respiratory compensation cannot explain a Delta AG of +18 with a Delta HCO3- of only 2.",
                    "Correct: Two opposing metabolic processes—ketoacidosis (HAGMA) and vomiting-induced contraction metabolic alkalosis—cancel out on pH while leaving AG 30.",
                    "Wrong: Renal reclamation cannot clear a massive ketoacid anion gap; the elevated AG confirms unbuffered organic acid load.",
                    "Wrong: Hypochloremia from vomiting raises HCO3- equimolarly rather than creating a fake anion gap."
                )
            )
        )

        return ParsedModulePayload(
            title = "Renal Acid-Base & Tubular Physiology",
            sections = sections,
            questions = questions
        )
    }

    const val SAMPLE_SUBJECT_TAG = "Pathophysiology"
    val SAMPLE_DIFFICULTY = DifficultyTier.APPLIED_SCENARIO.name
    const val SAMPLE_SOURCE_TYPE = "SAMPLE"
    const val SAMPLE_SOURCE_SUMMARY = "Pre-loaded Offline Vault Module"
}
