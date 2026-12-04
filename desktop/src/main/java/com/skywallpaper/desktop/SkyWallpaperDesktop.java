package com.skywallpaper.desktop;

import me.friwi.jcefmaven.CefAppBuilder;
import me.friwi.jcefmaven.MavenCefAppHandlerAdapter;

import org.cef.CefApp;
import org.cef.CefClient;
import org.cef.CefSettings;
import org.cef.browser.CefBrowser;

import javax.swing.JFrame;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Toolkit;

public class SkyWallpaperDesktop {

    public static void main(String[] args) {

        try {

            CefAppBuilder builder =
                    new CefAppBuilder();

            CefSettings settings =
                    builder.getCefSettings();

            settings.windowless_rendering_enabled = false;

            builder.setAppHandler(
                    new MavenCefAppHandlerAdapter() {
                    }
            );

            CefApp cefApp =
                    builder.build();

            CefClient client =
                    cefApp.createClient();

            /*
             * Create browser.
             *
             * Start with about:blank and load
             * our application explicitly afterwards.
             */
            CefBrowser browser =
                    client.createBrowser(
                            "about:blank",
                            false,
                            false
                    );

            /*
             * Create window.
             */
            JFrame frame =
                    new JFrame("SkyWallpaper");

            frame.setDefaultCloseOperation(
                    JFrame.EXIT_ON_CLOSE
            );

            frame.setLayout(
                    new BorderLayout()
            );

            frame.add(
                    browser.getUIComponent(),
                    BorderLayout.CENTER
            );

            /*
             * Full screen.
             */
            Dimension screen =
                    Toolkit
                            .getDefaultToolkit()
                            .getScreenSize();

            frame.setUndecorated(true);

            frame.setSize(
                    screen.width,
                    screen.height
            );

            frame.setLocation(0, 0);

            frame.setVisible(true);

            /*
             * IMPORTANT:
             * Load Spring Boot AFTER the
             * browser component is visible.
             */
            browser
                    .getMainFrame()
                    .loadURL(
                            "http://localhost:8080/"
                    );

            System.out.println(
                    "SkyWallpaper browser started."
            );

        } catch (Exception e) {

            e.printStackTrace();

        }
    }
}