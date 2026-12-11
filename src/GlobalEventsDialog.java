import javax.swing.*;
import java.awt.*;

public class GlobalEventsDialog extends JDialog {

    public GlobalEventsDialog(JFrame parent, EventManager eventManager) {
        super(parent, "Wszystkie wydarzenia (Widok globalny)", true);

        setSize(650, 400);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        EventTablePanel tablePanel = new EventTablePanel(eventManager, null, true);
        add(tablePanel, BorderLayout.CENTER);
        add(tablePanel.createButtonBar(this::dispose), BorderLayout.SOUTH);
    }
}