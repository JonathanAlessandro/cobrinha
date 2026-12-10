package br.com.cobrinha;

interface GameOption {
    String title();
    int requiredRecord();
    int menuColor();

    default boolean unlocked(int best) {
        return best >= requiredRecord();
    }
}
