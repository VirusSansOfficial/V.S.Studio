package com.VirSans.VSstudio;

public class CustomScript extends Component {

    private String scriptName = "NewScript.java";
    private String sourceCode = "// Write custom engine behavior here\n";

    public CustomScript(String scriptName) {
        this.scriptName = scriptName;
    }

    @Override
    public String getComponentName() {
        return "Script: " + scriptName;
    }

    @Override
    public void start() {
        // Runs when game starts or object spawns
    }

    @Override
    public void update(float deltaTime) {
        // Runs every frame
    }

    public String getSourceCode() { return sourceCode; }
    public void setSourceCode(String code) { this.sourceCode = code; }
}