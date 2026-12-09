import javax.swing.*;
/** Empty-list message whose layout and styling is editable in EmptyBinderStateForm.form. */
public final class EmptyBinderStateForm {
    private JPanel mainPanel;
    private JLabel lblTitle, lblDescription;
    public EmptyBinderStateForm(String title, String description) {
        if (mainPanel == null || lblTitle == null || lblDescription == null)
            throw new IllegalStateException("EmptyBinderStateForm.form bindings missing.");
        lblTitle.setText(title);
        lblDescription.setText(description);
    }
    public JPanel getPanel() { return mainPanel; }
}
