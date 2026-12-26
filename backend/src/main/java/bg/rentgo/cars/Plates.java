package bg.rentgo.cars;

/** Уеднаквява регистрационните номера, за да се откриват повторенията. */
public final class Plates {

    private static final String CYRILLIC = "АВЕКМНОРСТУХ";
    private static final String LATIN = "ABEKMHOPCTYX";

    private Plates() {
    }

    // Маха интервалите и заменя кирилските букви с еднакво изглеждащите латински.
    public static String normalize(String plate) {
        StringBuilder result = new StringBuilder();
        for (char c : plate.toUpperCase().toCharArray()) {
            int index = CYRILLIC.indexOf(c);
            if (!Character.isWhitespace(c) && c != '-') {
                result.append(index >= 0 ? LATIN.charAt(index) : c);
            }
        }
        return result.toString();
    }
}
