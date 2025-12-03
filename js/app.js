// JAM-RAFT Client-Side JavaScript

// WebSocket connection
let ws = null;
const contextPath = window.location.pathname.substring(0, window.location.pathname.indexOf('/', 1));

// Initialize WebSocket connection
function initWebSocket() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const userId = document.body.dataset.userId;
    const wsUrl = `${protocol}//${window.location.host}${contextPath}/ws/state?userId=${userId}`;

    ws = new WebSocket(wsUrl);

    ws.onopen = function () {
        console.log('WebSocket connected');
        updateConnectionStatus(true);
        // Start heartbeat
        startHeartbeat();
    };

    ws.onmessage = function (event) {
        console.log('WebSocket message:', event.data);
        if (event.data === 'pong') {
            return;
        }
        try {
            handleWebSocketMessage(JSON.parse(event.data));
        } catch (e) {
            console.error('Error parsing WebSocket message:', e);
        }
    };

    ws.onerror = function (error) {
        console.error('WebSocket error:', error);
        updateConnectionStatus(false);
    };

    ws.onclose = function () {
        console.log('WebSocket disconnected');
        updateConnectionStatus(false);
        stopHeartbeat();

        // Attempt to reconnect after 3 seconds
        setTimeout(initWebSocket, 3000);
    };
}

let heartbeatInterval;

function startHeartbeat() {
    stopHeartbeat();
    heartbeatInterval = setInterval(() => {
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send("ping");
        }
    }, 30000); // 30 seconds
}

function stopHeartbeat() {
    if (heartbeatInterval) {
        clearInterval(heartbeatInterval);
        heartbeatInterval = null;
    }
}

// Handle WebSocket messages
function handleWebSocketMessage(message) {
    console.log('Handling message:', message);

    switch (message.event) {
        case 'leaderChange':
            handleLeaderChange(message.leaderId);
            break;
        case 'queueUpdate':
            handleQueueUpdate();
            break;
        case 'playbackStatus':
            handlePlaybackStatus(message);
            break;
        case 'syncPlayback':
            handleSyncMessage(message);
            break;
    }
}

// Handle leader change
function handleLeaderChange(newLeaderId) {
    console.log('Leader changed to:', newLeaderId);
    // Reload page to update UI (Leader status needs reload or complex DOM update)
    // For now, reload is acceptable for leader change as it's a major state change
    // window.location.reload(); // DISABLED to prevent instability

    // Simple UI update
    const statusBadge = document.querySelector('.status-badge');
    if (statusBadge) {
        const currentUserId = document.body.dataset.userId;
        if (newLeaderId == currentUserId) {
            statusBadge.className = 'status-badge leader';
            statusBadge.textContent = '👑 You are the LEADER';
            // Show controls if hidden
            const controls = document.querySelector('.leader-controls');
            if (controls) controls.style.display = 'block';
        } else {
            statusBadge.className = 'status-badge follower';
            statusBadge.textContent = `👥 Follower (Leader: User #${newLeaderId})`;
            // Hide controls if visible
            const controls = document.querySelector('.leader-controls');
            if (controls) controls.style.display = 'none';
        }
    }
}

// Handle queue update
function handleQueueUpdate() {
    console.log('Queue updated, fetching new data...');
    fetch(`${contextPath}/queue`)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                updateQueueUI(data.queue);
            }
        })
        .catch(error => console.error('Error fetching queue:', error));
}

function updateQueueUI(queue) {
    const queueList = document.getElementById('queue-list');
    if (!queueList) return;

    if (!queue || queue.length === 0) {
        queueList.innerHTML = '<p class="empty-state">Queue is empty</p>';
        return;
    }

    let html = '';
    queue.forEach(entry => {
        let statusText = entry.status;
        if (entry.status === 'pending') {
            statusText = 'In Queue';
        } else if (entry.status === 'playing') {
            statusText = 'Playing ▶';
        } else if (entry.status === 'paused') {
            statusText = 'Paused ⏸';
        }

        html += `
            <div class="queue-item ${entry.status}">
                <div class="queue-info">
                    <span class="queue-filename">${entry.filename}</span>
                    <span class="queue-status">${statusText}</span>
                </div>
                <button class="btn btn-sm btn-danger" onclick="removeFromQueue(${entry.id})" style="margin-left: 10px;">🗑️</button>
            </div>
        `;
    });
    queueList.innerHTML = html;
}

// Handle playback status change
function handlePlaybackStatus(message) {
    console.log('Playback status:', message.status);

    const audioPlayer = document.getElementById('audio-player');
    const videoPlayer = document.getElementById('video-player');
    const nowPlaying = document.getElementById('now-playing');

    // Reset players if new file
    if (message.status === 'playing' && message.fileId) {
        const mediaUrl = `${contextPath}/media/download/${message.fileId}`;

        // Check if already playing this file to avoid reload
        const currentSrc = audioPlayer.style.display === 'block' ? audioPlayer.src : videoPlayer.src;
        if (!currentSrc.includes(mediaUrl)) {
            audioPlayer.pause();
            videoPlayer.pause();
            audioPlayer.style.display = 'none';
            videoPlayer.style.display = 'none';

            if (nowPlaying) {
                let activePlayer = audioPlayer.style.display === 'block' ? audioPlayer :
                    (videoPlayer.style.display === 'block' ? videoPlayer : null);

                if (!activePlayer) return;

                // Setup sync listeners (returns new player instance)
                activePlayer = setupSyncListeners(activePlayer);

                isRemoteUpdate = true;

                if (message.paused && !activePlayer.paused) {
                    activePlayer.pause();
                } else if (!message.paused && activePlayer.paused) {
                    activePlayer.play().catch(e => {
                        console.log('Auto-play blocked:', e);
                        if (e.name === 'NotAllowedError') {
                            const overlay = document.getElementById('autoplay-overlay');
                            if (overlay) overlay.style.display = 'flex';
                        }
                    });
                }

                // Reset flag
                setTimeout(() => { isRemoteUpdate = false; }, 100);
            }
        }
    } else if (message.status === 'paused') {
        if (nowPlaying) {
            nowPlaying.textContent = 'Paused';
        }
    }
}

// Sync logic
let isRemoteUpdate = false;

function setupSyncListeners(player) {
    console.log('Setting up sync listeners for', player.id);
    // Remove existing listeners to avoid duplicates
    const newPlayer = player.cloneNode(true);
    player.parentNode.replaceChild(newPlayer, player);

    // Re-select
    const activePlayer = document.getElementById(newPlayer.id);

    // Only leader sends sync
    const statusBadge = document.querySelector('.status-badge');
    const isLeader = statusBadge && statusBadge.classList.contains('leader');

    if (isLeader) {
        ['play', 'pause', 'seeked', 'ratechange'].forEach(event => {
            activePlayer.addEventListener(event, (e) => {
                if (isRemoteUpdate) return;

                const syncData = {
                    event: 'syncPlayback',
                    action: event,
                    currentTime: activePlayer.currentTime,
                    playbackRate: activePlayer.playbackRate,
                    paused: activePlayer.paused
                };

                if (ws && ws.readyState === WebSocket.OPEN) {
                    ws.send(JSON.stringify(syncData));
                }
            });
        });

        // Auto-remove on finish
        activePlayer.addEventListener('ended', () => {
            console.log('Playback ended, requesting removal/next');
            fetch(`${contextPath}/queue/finish`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: 'action=finish'
            });
        });
    } else {
        // Followers have controls enabled for volume but events are not sent
        activePlayer.controls = true;
    }

    return activePlayer;
}

function handleSyncMessage(message) {
    const audioPlayer = document.getElementById('audio-player');
    const videoPlayer = document.getElementById('video-player');
    const activePlayer = audioPlayer.style.display === 'block' ? audioPlayer :
        (videoPlayer.style.display === 'block' ? videoPlayer : null);

    if (!activePlayer) return;

    isRemoteUpdate = true;

    // Sync state
    if (Math.abs(activePlayer.currentTime - message.currentTime) > 0.5) {
        activePlayer.currentTime = message.currentTime;
    }

    if (activePlayer.playbackRate !== message.playbackRate) {
        activePlayer.playbackRate = message.playbackRate;
    }

    if (message.paused && !activePlayer.paused) {
        activePlayer.pause();
    } else if (!message.paused && activePlayer.paused) {
        activePlayer.play().catch(e => {
            console.log('Auto-play blocked:', e);
            if (e.name === 'NotAllowedError') {
                const overlay = document.getElementById('autoplay-overlay');
                if (overlay) overlay.style.display = 'flex';
            }
        });
    }

    // Reset flag after short delay
    setTimeout(() => {
        isRemoteUpdate = false;
    }, 100);
}

function enableAudio() {
    const overlay = document.getElementById('autoplay-overlay');
    if (overlay) overlay.style.display = 'none';

    // Try to play active player
    const audioPlayer = document.getElementById('audio-player');
    const videoPlayer = document.getElementById('video-player');
    const activePlayer = audioPlayer.style.display === 'block' ? audioPlayer :
        (videoPlayer.style.display === 'block' ? videoPlayer : null);

    if (activePlayer) {
        activePlayer.play().catch(e => console.error('Still failed to play:', e));
    }
}

// Play queue (leader only)
function playQueue(event) {
    if (event) event.preventDefault();
    console.log('playQueue called');

    fetch(`${contextPath}/queue/play`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: 'action=play'
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                console.log('Playback started');
            } else {
                alert('Failed to start playback: ' + (data.error || data.message));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('Error starting playback');
        });
}

// Pause queue (leader only)
function pauseQueue(event) {
    if (event) event.preventDefault();
    console.log('pauseQueue called');

    fetch(`${contextPath}/queue/pause`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: 'action=pause'
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                console.log('Playback paused');
            } else {
                alert('Failed to pause playback: ' + (data.error || data.message));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('Error pausing playback');
        });
}

// File input handler
document.addEventListener('DOMContentLoaded', function () {
    const fileInput = document.getElementById('file-input');
    const fileName = document.getElementById('file-name');

    if (fileInput && fileName) {
        fileInput.addEventListener('change', function () {
            if (this.files && this.files[0]) {
                fileName.textContent = this.files[0].name;
            }
        });
    }

    // Initialize WebSocket
    initWebSocket();

    // Handle file upload
    const uploadForm = document.querySelector('.upload-form');
    if (uploadForm) {
        uploadForm.addEventListener('submit', function (e) {
            e.preventDefault();

            const formData = new FormData(this);
            const submitBtn = this.querySelector('button[type="submit"]');
            const originalText = submitBtn.textContent;

            submitBtn.disabled = true;
            submitBtn.textContent = 'Uploading...';

            fetch(this.action, {
                method: 'POST',
                body: formData
            })
                .then(response => response.json())
                .then(data => {
                    if (data.success) {
                        alert('File uploaded successfully!');
                        this.reset();
                        document.getElementById('file-name').textContent = 'Choose MP3 or MP4 file...';
                        // Refresh library
                        window.location.reload();
                    } else {
                        alert('Upload failed: ' + (data.error || data.message));
                    }
                })
                .catch(error => {
                    console.error('Error:', error);
                    alert('Error uploading file');
                })
                .finally(() => {
                    submitBtn.disabled = false;
                    submitBtn.textContent = originalText;
                });
        });
    }
});

// Remove from queue (leader only)
function removeFromQueue(entryId) {
    if (!confirm('Are you sure you want to remove this item?')) return;

    fetch(`${contextPath}/queue/remove`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: `action=remove&entryId=${entryId}`
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                console.log('Item removed from queue');
            } else {
                alert('Failed to remove item: ' + (data.error || data.message));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('Error removing item');
        });
}
