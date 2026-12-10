package com.megacrit.cardcrawl.saveAndContinue;
public class SaveFile {
    public enum SaveType { POST_COMBAT }
    public SaveType saveType;
    public com.google.gson.JsonElement exam;
    public SaveFile(SaveType type) {
        saveType = type;
        exam = basemod.BaseMod.saveFields.get("VocabularySpire:exam_run").onSaveRaw();
    }
}
