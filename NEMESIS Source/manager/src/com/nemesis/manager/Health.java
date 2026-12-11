package com.nemesis.manager;

import java.util.ArrayList;
import java.util.List;

/** The home screen's health row: what `nemesis health` and the install queue say about the unit. */
final class Health {
    /** In the order the row shows them when several are true. */
    static final int OK = 0, SAFE = 1, REPAIR = 2, SERVICE = 3;

    static final class State {
        int kind = OK;
        /** Why packages are off: 1 safe mode was turned on, 2 Android failed to start, 3 Android kept restarting. */
        int safe;
        /** The package installed last, the first one to suspect. Empty when there is none. */
        String lastId = "", lastName = "";
        /** "<package-id>/<name>" of each service that was given up on. */
        final List<String> services = new ArrayList<String>();
        /** Names of the packages whose LivePatch output is damaged. */
        final List<String> repairs = new ArrayList<String>();
    }

    private Health() {
    }

    /** null when `out` is not health's answer (the CLI failed, or an older nemesis): the row stays hidden. */
    static State parse(String out, List<String> repairs) {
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
                s.lastId = bar < 0 ? line.substring(5) : line.substring(5, bar);
                s.lastName = bar < 0 || bar + 1 >= line.length() ? s.lastId : line.substring(bar + 1);
            } else if (line.startsWith("service=") && line.length() > 8) {
                s.services.add(line.substring(8));
            }
        }
        if (!seen) return null;
        if (repairs != null) s.repairs.addAll(repairs);
        s.kind = s.safe > 0 ? SAFE : !s.repairs.isEmpty() ? REPAIR : !s.services.isEmpty() ? SERVICE : OK;
        return s;
    }

    /** The packages waiting for a repair: jobs boot made for a damaged LivePatch output, not running yet. */
    static List<String> repairs(List<Queue.Job> jobs) {
        List<String> out = new ArrayList<String>();
        for (int i = 0; i < jobs.size(); i++) {
            Queue.Job j = jobs.get(i);
            if ("repair".equals(j.action) && !j.active()) out.add(j.name.length() > 0 ? j.name : j.id);
        }
        return out;
    }
}
