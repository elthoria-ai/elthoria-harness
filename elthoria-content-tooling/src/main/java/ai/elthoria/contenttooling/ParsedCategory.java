package ai.elthoria.contenttooling;



import java.util.Objects;

/**
 * Represents a parsed category with a base name and a numerical value.
 */
public class ParsedCategory {
    private final String baseName;
    private final int number;

    /**
     * Constructs a ParsedCategory with the specified base name and number.
     *
     * @param baseName The base name of the category.
     * @param number   The numerical value associated with the category.
     */
    public ParsedCategory(String baseName, int number) {
        this.baseName = baseName;
        this.number = number;
    }

    /**
     * Returns the base name of the category.
     *
     * @return The base name.
     */
    public String getBaseName() {
        return baseName;
    }

    /**
     * Returns the numerical value associated with the category.
     *
     * @return The numerical value.
     */
    public int getNumber() {
        return number;
    }

    @Override
    public String toString() {
        return "ParsedCategory{" +
                "baseName='" + baseName + '\'' +
                ", number=" + number +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        ParsedCategory that = (ParsedCategory) o;

        if (number != that.number) return false;
        return Objects.equals(baseName, that.baseName);
    }

    @Override
    public int hashCode() {
        int result = baseName != null ? baseName.hashCode() : 0;
        result = 31 * result + number;
        return result;
    }
}
