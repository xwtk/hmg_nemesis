package com.nemesis.manager;

import java.util.ArrayList;
import java.util.List;

/** What `nemesis health` says about the unit: the safe mode bar and the stopped services' row. */
final class Health {
    /** What to show; safe mode goes first. */
    static final int OK = 0, SAFE = 1, SERVICE = 2;

    static final class State {
        int kind = OK;
        /** Why packages are off: 1 safe mode was turned on, 2 Android failed to start, 3 Android kept restarting. */
        int safe;
        /** The package installed last, the first one to suspect. Empty when there is none. */
        String lastName = "";
        /** "<package-id>/<name>" of each service that was given up on. */
        final List<String> services = new ArrayList<String>();
    }

    private Health() {
    }

    /** null when `out` is not health's answer (the CLI failed, or an older nemesis): nothing is shown. */
    static State parse(String out) {
        State s = new State();
        boolean seen = false;
        String[] lines = out == null ? new String[0] : out.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.startsWith("safe=")) {
                try {
                    s.safe = Integer.parseInt(line.substring(5));
                } catch (NumberFormatException e) {
                    return null;
                }
                if (s.safe < 0 || s.safe > 3) return null;
                seen = true;
            } else if (line.startsWith("last=")) {
                int bar = line.indexOf('|');
                s.lastName = bar < 0 ? line.substring(5) : bar + 1 < line.length() ? line.substring(bar + 1) : line.substring(5, bar);
            } else if (line.startsWith("service=") && line.length() > 8) {
                s.services.add(line.substring(8));
            }
        }
        if (!seen) return null;
        s.kind = s.safe > 0 ? SAFE : !s.services.isEmpty() ? SERVICE : OK;
        return s;
    }
}
