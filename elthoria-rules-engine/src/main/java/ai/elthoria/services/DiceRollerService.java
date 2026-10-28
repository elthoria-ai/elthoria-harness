package ai.elthoria.services;


import org.springframework.stereotype.Service;

import java.util.Random;

@Service
public class DiceRollerService {
    private final Random random = new Random();

    public int rollDie(int sides) {
        return random.nextInt(sides) + 1;
    }

    public int rollDice(int numberOfDice, int sides) {
        int total = 0;
        for (int i = 0; i < numberOfDice; i++) {
            total += rollDie(sides);
        }
        return total;
    }
}
