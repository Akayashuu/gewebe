package dev.vsk.vitrail.style;

import dev.vsk.vitrail.source.Cursor;
import dev.vsk.vitrail.source.SyntaxException;

enum Syntax {
    KEYWORD {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            String word = cursor.name();
            return Keyword.named(word).orElseThrow(() -> cursor.fault("unknown word " + word));
        }
    },
    LENGTH {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            return Lengths.read(cursor, scale);
        }
    },
    AMOUNT {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            return new Amount(Lengths.number(cursor));
        }
    },
    SPAN {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            cursor.expect("span");
            cursor.skipBlanks();
            return new Amount(Math.max(1, Lengths.number(cursor)));
        }
    },
    DURATION {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            double number = Lengths.number(cursor);
            if (cursor.take("ms")) {
                return new Amount(number);
            }
            cursor.expect("s");
            return new Amount(number * SECOND);
        }
    },
    COLOUR {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            return Colours.read(cursor);
        }
    },
    FILL {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            return Fills.read(cursor);
        }
    },
    SHADOW {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            return Fills.shadow(cursor, scale);
        }
    },
    TRACKS {
        @Override
        Value read(Cursor cursor, Scale scale) throws SyntaxException {
            return Columns.read(cursor, scale);
        }
    };

    private static final double SECOND = 1000;

    abstract Value read(Cursor cursor, Scale scale) throws SyntaxException;
}
