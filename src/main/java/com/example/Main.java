package com.example;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class Main {

    public static void main(String[] args) throws IOException {

        String[][] TIPI = {
            {"txt", "text/plain; charset=utf-8"},
            {"md",  "text/markdown; charset=utf-8"},
            {"csv", "text/csv; charset=utf-8"},
        };
        boolean ok = true;
        boolean badRequest = false;
        boolean notFound = false;
        boolean notImplemented = false;
        ServerSocket s = new ServerSocket(3000);
        System.out.println("Server in ascolto sulla porta 3000...");

        Socket ss = s.accept();
        System.out.println("Client connesso");

        BufferedReader in = new BufferedReader(new InputStreamReader(ss.getInputStream()));
        PrintWriter out = new PrintWriter(ss.getOutputStream(), true);

        String richiesta = in.readLine();
        if (richiesta == null) {
            ss.close();
            s.close();
            return;
        }

        // Divide la richiesta in token separati da spazi
        String[] parti = richiesta.trim().split("\\s+");

        if (parti.length == 0 || parti[0].isEmpty()) {
            badRequest = true;
            ok = false;
        }

        File cartella = new File("documenti");
        String nomeFile = "";

        if (parti[0].equalsIgnoreCase("LEGGI")) {
            if (parti.length < 2) {
                badRequest = true;
                ok = false;
                nomeFile = "";
            } else {
                nomeFile = parti[1];
            }
        } else {
            nomeFile = parti[0];
        }

        File file = new File(cartella, nomeFile);

        if (ok && !file.isFile() && !nomeFile.contains(".")) {
            File[] files = cartella.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (!f.isFile()) {
                        continue;
                    }
                    String nomeCompleto = f.getName();
                    String nomeSenzaEstensione;
                    if (nomeCompleto.contains(".")) {
                        nomeSenzaEstensione = nomeCompleto.substring(0, nomeCompleto.lastIndexOf('.'));
                    } else {
                        nomeSenzaEstensione = nomeCompleto;
                    }
                    if (nomeSenzaEstensione.equalsIgnoreCase(nomeFile)) {
                        nomeFile = nomeCompleto;
                        file = f;
                        break;
                    }
                }
            }
        }

        if (ok && !file.isFile()) {
            if (parti[0].equalsIgnoreCase("LEGGI")) {
                notFound = true;
            } else {
                notImplemented = true;
            }
            ok = false;
        }

        if (ok) {
            byte[] dati = Files.readAllBytes(file.toPath());
            String contenuto = new String(dati, StandardCharsets.UTF_8);
            String estensione = nomeFile.substring(nomeFile.lastIndexOf('.') + 1);

            // ---- MODIFICA: flag per sapere se il tipo è stato gestito ----
            boolean trovato = false;
            for (String[] tipo : TIPI) {
                if (tipo[0].equalsIgnoreCase(estensione)) {
                    out.println("200 OK");
                    out.println("Content-Type: " + tipo[1]);
                    out.println("Content-Length: " + dati.length);
                    out.println();
                    out.print(contenuto);
                    out.flush();
                    trovato = true;
                    break;
                }
            }

            // Estensione esistente ma non supportata: rispondi comunque
            if (!trovato) {
                out.println("501 Not Implemented");
                out.println();
                out.flush();
            }
        } else {
            if (badRequest) out.println("400 Bad Request");
            else if (notFound) out.println("404 Not Found");
            else if (notImplemented) out.println("501 Not Implemented");
            out.println();
            out.flush();
        }

        ss.close();
        s.close();
    }
}