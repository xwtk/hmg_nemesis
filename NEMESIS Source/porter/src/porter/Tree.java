package porter;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Smali.fromTexts, class by class: a class is parsed when it is first asked for. A port reads a few dozen of an app's
 * hundreds of classes, and on the unit the text of all the others cost more than the port itself.
 */
abstract class Tree extends AbstractMap<String, Smali.Cls> {
    /** every class and its superclass, in fromTexts' order */
    final Map<String, String> sup;
    private final Map<String, Smali.Cls> made = new HashMap<String, Smali.Cls>();

    Tree(Map<String, String> sup) {
        this.sup = sup;
    }

    abstract Smali.Cls make(String path);

    static Tree of(final Map<String, String> texts) {
        return new Tree(supers(texts)) {
            Smali.Cls make(String path) {
                return new Smali.Cls(path, texts.get(path));
            }
        };
    }

    /** path -> .super, in walk order; Dex.Texts knows them without making the texts */
    private static Map<String, String> supers(Map<String, String> texts) {
        List<String> paths = new ArrayList<String>(texts.keySet());
        Collections.sort(paths, Smali.WALK_ORDER);
        Map<String, String> out = new LinkedHashMap<String, String>();
        for (String p : paths)
            out.put(name(p), texts instanceof Dex.Texts ? ((Dex.Texts) texts).sup(p) : sup(texts.get(p)));
        return out;
    }

    private static String sup(String text) {
        int i = text.indexOf("\n.super "), e = text.indexOf('\n', i + 1);
        return i < 0 ? null : Py.split(text.substring(i + 1, e < 0 ? text.length() : e)).get(1);
    }

    static String name(String path) {
        return "L" + path.substring(0, path.length() - 6) + ";";
    }

    @Override
    public Smali.Cls get(Object c) {
        Smali.Cls x = made.get(c);
        if (x == null && sup.containsKey(c))
            made.put((String) c, x = make(Main.pathOf((String) c)));
        return x;
    }

    @Override
    public boolean containsKey(Object c) {
        return sup.containsKey(c);
    }

    @Override
    public int size() {
        return sup.size();
    }

    @Override
    public Set<String> keySet() {
        return Collections.unmodifiableSet(sup.keySet());
    }

    @Override
    public Set<Map.Entry<String, Smali.Cls>> entrySet() { // makes them all, one by one
        return new AbstractSet<Map.Entry<String, Smali.Cls>>() {
            public int size() {
                return sup.size();
            }

            public Iterator<Map.Entry<String, Smali.Cls>> iterator() {
                final Iterator<String> it = sup.keySet().iterator();
                return new Iterator<Map.Entry<String, Smali.Cls>>() {
                    public boolean hasNext() {
                        return it.hasNext();
                    }

                    public Map.Entry<String, Smali.Cls> next() {
                        String c = it.next();
                        return new SimpleImmutableEntry<String, Smali.Cls>(c, get(c));
                    }

                    public void remove() {
                        throw new UnsupportedOperationException();
                    }
                };
            }
        };
    }
}
