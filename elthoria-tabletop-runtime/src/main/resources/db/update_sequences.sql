-- Update sequence for spell_book table
ALTER SEQUENCE PUBLIC.SPELL_BOOK_ID_SEQ RESTART WITH 4;

-- Update sequence for character_classes table if needed
ALTER SEQUENCE PUBLIC.CHARACTER_CLASSES_ID_SEQ RESTART WITH 8;

-- Update sequence for spells table
ALTER SEQUENCE PUBLIC.SPELLS_ID_SEQ RESTART WITH 42;

-- Update sequence for spell_levels table
ALTER SEQUENCE PUBLIC.SPELL_LEVELS_ID_SEQ RESTART WITH 47;
