package bg.rentgo.ai.recommendation;

/** Превръща свободен текст във филтри. Никога не избира автомобили. */
public interface NeedsInterpreter {

    boolean isEnabled();

    CarNeeds interpret(String text);
}
