package vocabularyspire;

enum GameMode {
   LEARNING("学习模式"),
   REVIEW("刷词模式"),
   VANILLA("原版模式");

   final String label;

   GameMode(String label) {
      this.label = label;
   }

   static GameMode fromReview(boolean review) {
      return review ? REVIEW : LEARNING;
   }

}
