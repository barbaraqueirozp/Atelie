package com.example.ateli;

import android.app.Application;

import com.example.ateli.api.ApiClient;

public class AtelieApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();


        ApiClient.inicializar(this);
    }
}