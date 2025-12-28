/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 ****************************************************************/
package org.apache.james.acme;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import jakarta.inject.Inject;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.HttpUtil;
import io.netty.handler.codec.http.HttpVersion;

/**
 * HTTP-01 challenge handler for ACME domain validation.
 * <p>
 * This handler starts a simple HTTP server that responds to ACME challenge
 * requests at the path {@code /.well-known/acme-challenge/{token}}.
 * </p>
 * <p>
 * The handler uses Netty for efficient non-blocking HTTP handling.
 * </p>
 */
public class Http01ChallengeHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(Http01ChallengeHandler.class);
    private static final String CHALLENGE_PATH_PREFIX = "/.well-known/acme-challenge/";

    private final Map<String, String> pendingChallenges = new ConcurrentHashMap<>();
    private final AcmeConfiguration configuration;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;
    private volatile boolean running = false;

    /**
     * Creates a new challenge handler with the specified configuration.
     *
     * @param configuration the ACME configuration
     */
    @Inject
    public Http01ChallengeHandler(AcmeConfiguration configuration) {
        this.configuration = configuration;
    }

    /**
     * Register a pending challenge.
     *
     * @param token challenge token from the ACME server
     * @param authorization full authorization response (token + thumbprint)
     */
    public void registerChallenge(String token, String authorization) {
        LOGGER.info("Registering HTTP-01 challenge for token: {}", token);
        pendingChallenges.put(token, authorization);
    }

    /**
     * Remove a challenge after completion.
     *
     * @param token challenge token to remove
     */
    public void removeChallenge(String token) {
        LOGGER.info("Removing HTTP-01 challenge for token: {}", token);
        pendingChallenges.remove(token);
    }

    /**
     * Get authorization for a token.
     *
     * @param token challenge token
     * @return authorization if registered
     */
    public Optional<String> getAuthorization(String token) {
        return Optional.ofNullable(pendingChallenges.get(token));
    }

    /**
     * Check if a challenge is pending for the given token.
     *
     * @param token the challenge token
     * @return true if a challenge is pending
     */
    public boolean hasPendingChallenge(String token) {
        return pendingChallenges.containsKey(token);
    }

    /**
     * Get the number of pending challenges.
     *
     * @return number of pending challenges
     */
    public int getPendingChallengeCount() {
        return pendingChallenges.size();
    }

    /**
     * Start the HTTP server for challenge responses.
     *
     * @throws AcmeException if server cannot start
     */
    public void start() throws AcmeException {
        start(configuration.getChallengeHttpPort());
    }

    /**
     * Start the HTTP server on the specified port.
     *
     * @param port HTTP port (typically 80)
     * @throws AcmeException if server cannot start
     */
    public void start(int port) throws AcmeException {
        if (running) {
            LOGGER.warn("Challenge handler already running");
            return;
        }

        LOGGER.info("Starting HTTP-01 challenge server on port {}", port);

        bossGroup = new NioEventLoopGroup(1);
        workerGroup = new NioEventLoopGroup();

        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel ch) {
                        ChannelPipeline pipeline = ch.pipeline();
                        pipeline.addLast(new HttpServerCodec());
                        pipeline.addLast(new HttpObjectAggregator(65536));
                        pipeline.addLast(new ChallengeHttpHandler());
                    }
                });

            serverChannel = bootstrap.bind(port).sync().channel();
            running = true;
            LOGGER.info("HTTP-01 challenge server started on port {}", port);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AcmeException("Interrupted while starting challenge server", e);
        } catch (Exception e) {
            shutdown();
            throw new AcmeException("Failed to start challenge server on port " + port, e);
        }
    }

    /**
     * Stop the HTTP server.
     */
    public void stop() {
        shutdown();
    }

    /**
     * Shutdown and cleanup resources.
     */
    private void shutdown() {
        if (!running) {
            return;
        }

        LOGGER.info("Stopping HTTP-01 challenge server");
        running = false;
        pendingChallenges.clear();

        if (serverChannel != null) {
            try {
                serverChannel.close().sync();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                LOGGER.warn("Interrupted while closing server channel");
            }
            serverChannel = null;
        }

        if (bossGroup != null) {
            bossGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
            bossGroup = null;
        }

        if (workerGroup != null) {
            workerGroup.shutdownGracefully(0, 5, TimeUnit.SECONDS);
            workerGroup = null;
        }

        LOGGER.info("HTTP-01 challenge server stopped");
    }

    /**
     * Check if the challenge server is running.
     *
     * @return true if the server is running
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Internal HTTP handler for ACME challenges.
     */
    private class ChallengeHttpHandler extends SimpleChannelInboundHandler<FullHttpRequest> {

        @Override
        protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) {
            String uri = request.uri();
            LOGGER.debug("Received HTTP request: {}", uri);

            if (!uri.startsWith(CHALLENGE_PATH_PREFIX)) {
                sendResponse(ctx, request, HttpResponseStatus.NOT_FOUND, "Not Found");
                return;
            }

            String token = uri.substring(CHALLENGE_PATH_PREFIX.length());
            Optional<String> authorization = getAuthorization(token);

            if (authorization.isPresent()) {
                LOGGER.info("Responding to HTTP-01 challenge for token: {}", token);
                sendResponse(ctx, request, HttpResponseStatus.OK, authorization.get());
            } else {
                LOGGER.warn("No pending challenge for token: {}", token);
                sendResponse(ctx, request, HttpResponseStatus.NOT_FOUND, "Challenge not found");
            }
        }

        private void sendResponse(ChannelHandlerContext ctx, FullHttpRequest request,
                                  HttpResponseStatus status, String content) {
            byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
            FullHttpResponse response = new DefaultFullHttpResponse(
                HttpVersion.HTTP_1_1,
                status,
                Unpooled.wrappedBuffer(bytes)
            );

            response.headers()
                .set(HttpHeaderNames.CONTENT_TYPE, "text/plain; charset=UTF-8")
                .setInt(HttpHeaderNames.CONTENT_LENGTH, bytes.length);

            boolean keepAlive = HttpUtil.isKeepAlive(request);
            if (keepAlive) {
                response.headers().set(HttpHeaderNames.CONNECTION, HttpHeaderValues.KEEP_ALIVE);
                ctx.writeAndFlush(response);
            } else {
                ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
            }
        }

        @Override
        public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
            LOGGER.error("Exception in challenge handler", cause);
            ctx.close();
        }
    }
}
