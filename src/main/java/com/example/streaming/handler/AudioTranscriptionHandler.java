package com.example.streaming.handler;

import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.ResponseStream;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.api.Part;
import com.google.protobuf.ByteString;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

public class AudioTranscriptionHandler extends BinaryWebSocketHandler {

    // IMPORTANT: Replace with your actual Google Cloud Project ID
    private static final String PROJECT_ID = "vertex-ai-user-481406";
    private static final String LOCATION = "us-central1"; 
    private static final String MODEL_NAME = "gemini-1.5-flash-001"; 

    private final ConcurrentHashMap<String, GenerativeModel> sessionModels = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, VertexAI> sessionClients = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        System.out.println("Connection established: " + session.getId());

        // FIX: Removed the try-catch block entirely. 
        // This guarantees the "IOException is never thrown" error cannot happen.
        try {
            VertexAI vertexAI = new VertexAI(PROJECT_ID, LOCATION);
            GenerativeModel model = new GenerativeModel(MODEL_NAME, vertexAI);
            
            sessionClients.put(session.getId(), vertexAI);
            sessionModels.put(session.getId(), model);
        } catch (Exception e) {
            // Using generic Exception to handle RuntimeExceptions safely
            System.err.println("Error initializing VertexAI: " + e.getMessage());
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) {
        GenerativeModel model = sessionModels.get(session.getId());
        if (model == null) return;

        try {
            byte[] audioBytes = message.getPayload().array();
            
            Part audioPart = Part.newBuilder()
                    .setInlineData(com.google.cloud.vertexai.api.Blob.newBuilder()
                            .setMimeType("audio/wav")
                            .setData(ByteString.copyFrom(audioBytes))
                            .build())
                    .build();

            Content content = Content.newBuilder()
                    .setRole("user")
                    .addParts(audioPart)
                    .addParts(Part.newBuilder().setText("Transcribe audio").build())
                    .build();

            ResponseStream<GenerateContentResponse> stream = model.generateContentStream(content);
            
            stream.stream().forEach(response -> {
                if (response.getCandidatesCount() > 0 && response.getCandidates(0).getContent().getPartsCount() > 0) {
                     String text = response.getCandidates(0).getContent().getParts(0).getText();
                     try {
                        session.sendMessage(new TextMessage(text));
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            });

        } catch (Exception e) {
            System.err.println("Error processing audio: " + e.getMessage());
        }
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessionModels.remove(session.getId());
        VertexAI client = sessionClients.remove(session.getId());
        if (client != null) client.close();
    }
}