package ai.elthoria.grid;

import ai.elthoria.grid.model.Grid;

/**
 * Interface for all grid generator algorithms
 */
public interface IGridGenerator {
    /**
     * Generate a grid based on configured parameters
     * @return The generated grid
     */
    Grid generate();
}
