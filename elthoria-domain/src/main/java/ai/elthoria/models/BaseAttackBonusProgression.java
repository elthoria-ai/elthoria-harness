package ai.elthoria.models;

import java.util.ArrayList;
import java.util.List;

public enum BaseAttackBonusProgression {
    FULL {
        @Override
        public List<Integer> getBABForLevel(int level) {
            List<Integer> bab = new ArrayList<>();
            int mainBAB = level;
            while (mainBAB > 0) {
                bab.add(mainBAB);
                mainBAB -= 5;
            }
            return bab;
        }
    },
    MEDIUM {
        @Override
        public List<Integer> getBABForLevel(int level) {
            List<Integer> bab = new ArrayList<>();
            int mainBAB = level * 3 / 4;
            while (mainBAB > 0) {
                bab.add(mainBAB);
                mainBAB -= 5;
            }
            return bab;
        }
    },
    POOR {
        @Override
        public List<Integer> getBABForLevel(int level) {
            List<Integer> bab = new ArrayList<>();
            int mainBAB = level / 2;
            while (mainBAB > 0) {
                bab.add(mainBAB);
                mainBAB -= 5;
            }
            return bab;
        }
    };

    public abstract List<Integer> getBABForLevel(int level);
}