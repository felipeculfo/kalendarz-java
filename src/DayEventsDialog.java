import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

public class DayEventsDialog extends JDialog {
    private final EventManager eventManager;
    private final int year;
    private final int month;
    private final int day;
    private final EventTablePanel tablePanel;

    public DayEventsDialog(JFrame parent, EventManager eventManager, int year, int month, int day) {
        super(parent, "Wydarzenia z dnia: " + LocalDate.of(year, month, day), true);
        this.eventManager = eventManager;
        this.year = year;
        this.month = month;
        this.day = day;

        setSize(550, 350);
        setLocationRelativeTo(parent);
        setLayout(new BorderLayout(10, 10));

        LocalDate date = LocalDate.of(year, month, day);
        tablePanel = new EventTablePanel(eventManager,
                ev -> ev.getEventDateTime().toLocalDate().equals(date), false);

        JButton addButton = new JButton("Dodaj");
        addButton.addActionListener(e -> addEvent());

        add(tablePanel, BorderLayout.CENTER);
        add(tablePanel.createButtonBar(this::dispose, addButton), BorderLayout.SOUTH);
    }

    private void addEvent() {
        EventDialog dialog = new EventDialog(this, "Nowe wydarzenie", year, month, day, null);
        dialog.setVisible(true);

        if (dialog.isConfirmed()) {
            eventManager.addEvent(dialog.getEventTitle(), dialog.getEventDescription(), dialog.getEventDateTime());
            tablePanel.refresh();
        }
    }
}