package br.com.jullynbr.app;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;
import com.jullynbr.app.plugins.ExoPlayerPlugin;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(ExoPlayerPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
