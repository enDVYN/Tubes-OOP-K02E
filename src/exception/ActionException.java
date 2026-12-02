/** Thrown when the player tries an action that is not allowed right now. */
public class ActionException extends Exception {
    private static final long serialVersionUID = 1L;

    public ActionException(String msg) {
        super(msg);
    }
}
