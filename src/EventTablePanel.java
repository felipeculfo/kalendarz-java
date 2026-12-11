import javax.swing.*;
import javax.swing.event.TableModelEvent;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Wspólna tabela wydarzeń z edycją w komórkach, edycją w oknie i usuwaniem.
 * Używana przez DayEventsDialog (jeden dzień) i GlobalEventsDialog (wszystkie wydarzenia).
 */
public class EventTablePanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final EventManager eventManager;
    private final Predicate<CalendarEvent> filter; // null = wszystkie wydarzenia
    private final boolean showDate;
    private final int timeCol;
    private final int titleCol;
    private final int descCol;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<CalendarEvent> shownEvents = new ArrayList<>();
    private boolean refreshing = false;

    public EventTablePanel(EventManager eventManager, Predicate<CalendarEvent> filter, boolean showDate) {
        this.eventManager = eventManager;
        this.filter = filter;
        this.showDate = showDate;

        int offset = showDate ? 1 : 0;
        this.timeCol = offset;
        this.titleCol = offset + 1;
        this.descCol = offset + 2;

        String[] columns = showDate
                ? new String[]{"Data", "Godzina", "Nazwa wydarzenia", "Notatka"}
                : new String[]{"Godzina", "Nazwa wydarzenia", "Notatka"};
        int[] widths = showDate ? new int[]{90, 60, 180, 220} : new int[]{70, 180, 250};

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return true;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFont(new Font("Arial", Font.PLAIN, 12));
        table.setRowHeight(22);
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        tableModel.addTableModelListener(this::onCellEdited);

        setLayout(new BorderLayout());
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    /** Przeładowuje tabelę z EventManagera. */
    public void refresh() {
        refreshing = true;
        try {
            tableModel.setRowCount(0);
            shownEvents = eventManager.getEvents().stream()
                    .filter(ev -> filter == null || filter.test(ev))
                    .collect(Collectors.toList());

            for (CalendarEvent ev : shownEvents) {
                LocalDateTime dt = ev.getEventDateTime();
                Object[] row = showDate
                        ? new Object[]{dt.format(DATE_FORMAT), dt.format(TIME_FORMAT), ev.getTitle(), ev.getDescription()}
                        : new Object[]{dt.format(TIME_FORMAT), ev.getTitle(), ev.getDescription()};
                tableModel.addRow(row);
            }
        } finally {
            refreshing = false;
        }
    }

    /** Zapis po edycji komórki bezpośrednio w tabeli. */
    private void onCellEdited(TableModelEvent e) {
        if (refreshing || e.getType() != TableModelEvent.UPDATE) return;

        int row = e.getFirstRow();
        if (row < 0 || row >= shownEvents.size()) return;

        CalendarEvent ev = shownEvents.get(row);
        int actualIndex = eventManager.getEvents().indexOf(ev);
        if (actualIndex == -1) return;

        String title = cell(row, titleCol).trim();
        String description = cell(row, descCol);

        LocalDateTime newDateTime;
        try {
            LocalDate date = showDate ? LocalDate.parse(cell(row, 0).trim(), DATE_FORMAT)
                    : ev.getEventDateTime().toLocalDate();
            LocalTime time = LocalTime.parse(cell(row, timeCol).trim(), TIME_FORMAT);
            newDateTime = LocalDateTime.of(date, time);
        } catch (DateTimeParseException ex) {
            rejectEdit("Data musi mieć format yyyy-MM-dd, a godzina HH:mm (np. 14:30).");
            return;
        }

        if (title.isEmpty()) {
            rejectEdit("Nazwa wydarzenia nie może być pusta.");
            return;
        }

        eventManager.updateEvent(actualIndex, title, description, newDateTime);
    }

    private String cell(int row, int col) {
        Object v = tableModel.getValueAt(row, col);
        return v == null ? "" : v.toString();
    }

    private void rejectEdit(String message) {
        JOptionPane.showMessageDialog(this, message, "Błąd", JOptionPane.WARNING_MESSAGE);
        SwingUtilities.invokeLater(this::refresh); // cofnij zmianę w tabeli
    }

    /** Zwraca zaznaczone wydarzenie albo null (po pokazaniu komunikatu). */
    private CalendarEvent getSelectedEvent() {
        if (table.isEditing()) table.getCellEditor().stopCellEditing();

        int row = table.getSelectedRow();
        if (row == -1 || row >= shownEvents.size()) {
            JOptionPane.showMessageDialog(this, "Wybierz wydarzenie z tabeli.", "Błąd", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return shownEvents.get(row);
    }

    /** Edycja zaznaczonego wydarzenia w osobnym oknie. */
    public void editSelected() {
        CalendarEvent ev = getSelectedEvent();
        if (ev == null) return;

        LocalDate d = ev.getEventDateTime().toLocalDate();
        EventDialog dialog = new EventDialog(SwingUtilities.getWindowAncestor(this), "Edycja wydarzenia",
                d.getYear(), d.getMonthValue(), d.getDayOfMonth(), ev);
        dialog.setVisible(true);

        if (dialog.isConfirmed()) {
            int actualIndex = eventManager.getEvents().indexOf(ev);
            if (actualIndex != -1) {
                eventManager.updateEvent(actualIndex, dialog.getEventTitle(),
                        dialog.getEventDescription(), dialog.getEventDateTime());
            }
            refresh();
        }
    }

    public void deleteSelected() {
        CalendarEvent ev = getSelectedEvent();
        if (ev == null) return;

        int actualIndex = eventManager.getEvents().indexOf(ev);
        if (actualIndex != -1) {
            eventManager.removeEvent(actualIndex);
            refresh();
        }
    }

    /** Pasek przycisków: [dodatkowe...] Edytuj zaznaczone, Usuń zaznaczone, Zamknij. */
    public JPanel createButtonBar(Runnable onClose, JButton... extraButtons) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 10));
        for (JButton b : extraButtons) bar.add(b);

        JButton edit = new JButton("Edytuj zaznaczone");
        edit.addActionListener(e -> editSelected());
        JButton delete = new JButton("Usuń zaznaczone");
        delete.addActionListener(e -> deleteSelected());
        JButton close = new JButton("Zamknij");
        close.addActionListener(e -> onClose.run());

        bar.add(edit);
        bar.add(delete);
        bar.add(close);
        return bar;
    }
}