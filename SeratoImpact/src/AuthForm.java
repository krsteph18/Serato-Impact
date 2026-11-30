import javax.swing.*;
import java.awt.event.ActionListener;

/** Login and registration visuals are entirely in AuthForm.form. Java binds actions only. */
public final class AuthForm {
    @FunctionalInterface public interface LoginAction { void accept(String email, char[] password); }
    @FunctionalInterface public interface SignupAction {
        void accept(String name, String contact, String email, char[] password, char[] confirmation);
    }
    private JPanel mainPanel;
    private JLabel lblTitle;
    private JTextField txtLoginEmail, txtSignupName, txtSignupContact, txtSignupEmail;
    private JPasswordField txtLoginPassword, txtSignupPassword, txtSignupConfirm;
    private JButton btnLogin, btnSignup, btnGuest;

    public AuthForm(LoginAction login, SignupAction signup, Runnable guest) {
        if (mainPanel == null || btnLogin == null || btnSignup == null || btnGuest == null)
            throw new IllegalStateException("AuthForm.form not initialized. Enable IntelliJ Swing UI Designer (binary class files).");
        ActionListener doLogin = e -> {
            char[] password = txtLoginPassword.getPassword();
            try { login.accept(txtLoginEmail.getText(), password); }
            finally { java.util.Arrays.fill(password, '\0'); txtLoginPassword.setText(""); }
        };
        btnLogin.addActionListener(doLogin);
        txtLoginPassword.addActionListener(doLogin);
        btnSignup.addActionListener(e -> {
            char[] password = txtSignupPassword.getPassword();
            char[] confirm = txtSignupConfirm.getPassword();
            try {
                signup.accept(txtSignupName.getText(), txtSignupContact.getText(),
                        txtSignupEmail.getText(), password, confirm);
            } finally {
                java.util.Arrays.fill(password, '\0');
                java.util.Arrays.fill(confirm, '\0');
                txtSignupPassword.setText(""); txtSignupConfirm.setText("");
            }
        });
        btnGuest.addActionListener(e -> guest.run());
    }
    public JPanel getMainPanel() { return mainPanel; }
}
