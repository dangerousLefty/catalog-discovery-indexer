package com.hamza.catalogdiscoveryindexer.service;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.Message;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import com.hamza.catalogdiscoveryindexer.model.Song;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class SqsSongMessagePoller {

    private static final Logger logger = LoggerFactory.getLogger(SqsSongMessagePoller.class);

    private final AmazonSQS amazonSQS;
    private final ObjectMapper objectMapper;
    private final SongIndexingService songIndexingService;
    private final String queueUrl;

    public SqsSongMessagePoller(
            AmazonSQS amazonSQS,
            ObjectMapper objectMapper,
            SongIndexingService songIndexingService,
            @Value("${sqs.published-songs-queue-url}") String queueUrl
    ) {
        this.amazonSQS = amazonSQS;
        this.objectMapper = objectMapper;
        this.songIndexingService = songIndexingService;
        this.queueUrl = queueUrl;
    }

    @Scheduled(fixedDelayString = "${indexer.poll-delay-ms}")
    public void pollMessages() {
        ReceiveMessageRequest request = new ReceiveMessageRequest()
                .withQueueUrl(queueUrl)
                .withMaxNumberOfMessages(5)
                .withWaitTimeSeconds(10);

        List<Message> messages = amazonSQS.receiveMessage(request).getMessages();

        if (messages.isEmpty()) {
            logger.info("No song publication messages found.");
            return;
        }

        for (Message message : messages) {
            processMessage(message);
        }
    }

    private void processMessage(Message message) {
        try {
            logger.info("Processing SQS message: {}", message.getMessageId());

            Song song = objectMapper.readValue(message.getBody(), Song.class);

            songIndexingService.indexSong(song);

            amazonSQS.deleteMessage(queueUrl, message.getReceiptHandle());

            logger.info("Indexed song {} and deleted message {}", song.getSongId(), message.getMessageId());

        } catch (Exception e) {
            logger.error("Failed to process SQS message {}. It will remain in the queue for retry.",
                    message.getMessageId(), e);
        }
    }
}