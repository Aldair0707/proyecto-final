package modelo.jbs;

import modelo.Usuario;
import java.io.Serializable;
import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpSession;
import modelo.Cliente;

@Named("oLogin")
@RequestScoped
public class LoginJB implements Serializable {
    private static final long serialVersionUID = 1L;
    private String cve;
    private String pwd;

    @Inject
    private Identificado identificado;

    public String getCve(){return cve;}
    public void setCve(String value){cve = value;}
    public String getPwd(){return pwd;}
    public void setPwd(String value){pwd = value;}

    public String login() {
        Usuario oUsu = new Cliente();
        String sRet = "index";

        oUsu.setClave(cve);
        oUsu.setPsswd(pwd);
        try {
            if(oUsu.buscarCvePwd()) {
                identificado.setUsuario(oUsu);
            } else {
                oUsu = new Usuario();
                oUsu.setClave(cve);
                oUsu.setPsswd(pwd);
                if (oUsu.buscarCvePwd()){
                    identificado.setUsuario(oUsu);
                } else {
                    sRet = "failure";
                }
            }
        } catch(Exception e) {
            sRet = "error";
            e.printStackTrace();
        }
        return sRet;
    }
    public String logout(){
        FacesContext facesContext = FacesContext.getCurrentInstance();
        identificado.setUsuario(null);
        HttpSession session =
        (HttpSession)facesContext.getExternalContext().
        getSession(false);
        if (session != null){
            session.invalidate();
        }
        return "index";
    }
}
