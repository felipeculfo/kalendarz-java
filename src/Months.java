/**
 * Provides access to predefined month objects.
 *
 * <p>The class stores objects representing the 12 months of a year
 * and allows access to them</p>
 */

public class Months {
    private static Month[] months = {
            new Month("01", "Styczeń", 31),
            new Month("02", "Luty", 28),
            new Month("03", "Marzec", 31),
            new Month("04", "Kwiecień", 30),
            new Month("05", "Maj", 31),
            new Month("06", "Czerwiec", 30),
            new Month("07", "Lipiec", 31),
            new Month("08", "Sierpień", 31),
            new Month("09", "Wrzesień", 30),
            new Month("10", "Październik", 31),
            new Month("11", "Listopad", 30),
            new Month("12", "Grudzień", 31)};


    /**
     * Allows access to the month corresponding to the given number.
     *
     * <p>The method decreases given number by one to account for a position in an array.</p>
     * @param n number in a year
     * @return Month object
     */
    public static Month getMonth(int n) {
        return months[n-1];
    }

}
