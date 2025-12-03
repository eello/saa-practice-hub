package site.eello.sph.util;

public class AppEnv {

    public static final String PROD = "prod";
    public static final String DEV = "dev";

    public static final String value;

    static {
        String appEnv = System.getenv("APP_ENV");
        value = appEnv != null ? appEnv : DEV;
    }
}
