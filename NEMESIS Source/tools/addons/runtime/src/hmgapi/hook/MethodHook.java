package hmgapi.hook;

import java.lang.reflect.Member;

/** HMG-API's hook, unchanged in shape: the patched app calls Points.enter/exit around the method. */
public abstract class MethodHook {
    int priority;

    protected void beforeHookedMethod(Param param) throws Throwable {}

    protected void afterHookedMethod(Param param) throws Throwable {}

    public static final class Param {
        public final Member method;
        public final Object thisObject;
        public final Object[] args;
        private Object result;
        private Throwable throwable;
        boolean returnEarly;

        Param(Member method, Object thisObject, Object[] args) {
            this.method = method;
            this.thisObject = thisObject;
            this.args = args;
        }

        public Object getResult() { return result; }

        public void setResult(Object result) {
            this.result = result;
            this.throwable = null;
            this.returnEarly = true;
        }

        public Throwable getThrowable() { return throwable; }

        public boolean hasThrowable() { return throwable != null; }

        public void setThrowable(Throwable throwable) {
            this.throwable = throwable;
            this.result = null;
            this.returnEarly = true;
        }

        void reset() {
            result = null;
            throwable = null;
            returnEarly = false;
        }

        public Object getResultOrThrowable() throws Throwable {
            if (throwable != null) throw throwable;
            return result;
        }
    }
}
