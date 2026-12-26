package tues.sipy.app.auth;

public interface Session extends CurrentUser {

    void end();
}
