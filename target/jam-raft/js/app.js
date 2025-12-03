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
        handleWebSocketMessage(JSON.parse(event.data));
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
        case 'playerSync':
            handlePlayerSync(message);
            break;
    }
}

function handlePlayerSync(message) {
    console.log('Player sync:', message);
    isSyncing = true; // Prevent echo

    const audioPlayer = document.getElementById('audio-player');
    const videoPlayer = document.getElementById('video-player');
    const player = audioPlayer.style.display !== 'none' ? audioPlayer : videoPlayer;

    if (player) {
        if (message.action === 'seek') {
            if (Math.abs(player.currentTime - message.time) > 0.5) {
                player.currentTime = message.time;
            }
        } else if (message.action === 'volume') {
            player.volume = message.level;
        } else if (message.action === 'play') {
            player.play().catch(console.error);
        } else if (message.action === 'pause') {
            player.pause();
        }
    }

    setTimeout(() => isSyncing = false, 100);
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

    // Reset players
    audioPlayer.pause();
    videoPlayer.pause();
    audioPlayer.style.display = 'none';
    videoPlayer.style.display = 'none';

    if (message.status === 'playing' && message.fileId) {
        const mediaUrl = `${contextPath}/media/download/${message.fileId}`;

        if (nowPlaying) {
            nowPlaying.textContent = `Playing: ${message.filename}`;
        }

        if (message.type === 'MP3') {
            audioPlayer.src = mediaUrl;
            audioPlayer.style.display = 'block';
            audioPlayer.play().catch(e => console.error('Audio play error:', e));
        } else if (message.type === 'MP4') {
            videoPlayer.src = mediaUrl;
            videoPlayer.style.display = 'block';
            videoPlayer.play().catch(e => console.error('Video play error:', e));
        }
    } else if (message.status === 'paused') {
        if (nowPlaying) {
            nowPlaying.textContent = 'Paused';
        }
        // We don't know what was playing, so just ensure everything is paused
        // If we wanted to keep the player visible, we'd need to know what was playing
        // For now, this is sufficient as per requirements
    }
}

// Update connection status indicator
function updateConnectionStatus(connected) {
    const statusDot = document.querySelector('.status-dot');
    const statusText = document.getElementById('ws-text');

    if (statusDot && statusText) {
        if (connected) {
            statusDot.classList.add('connected');
            statusText.textContent = 'Connected';
        } else {
            statusDot.classList.remove('connected');
            statusText.textContent = 'Disconnected';
        }
    }
}

// Add file to queue (leader only)
function addToQueue(fileId) {
    fetch(`${contextPath}/queue/add`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: `action=add&fileId=${fileId}`
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                console.log('File added to queue');
                // Queue update will be broadcast via WebSocket
            } else {
                alert('Failed to add file to queue: ' + (data.error || data.message));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert('Error adding file to queue');
        });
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

        // Reset players
        audioPlayer.pause();
        videoPlayer.pause();
        audioPlayer.style.display = 'none';
        videoPlayer.style.display = 'none';

        if (message.status === 'playing' && message.fileId) {
            const mediaUrl = `${contextPath}/media/download/${message.fileId}`;

            if (nowPlaying) {
                nowPlaying.textContent = `Playing: ${message.filename}`;
            }

            if (message.type === 'MP3') {
                audioPlayer.src = mediaUrl;
                audioPlayer.style.display = 'block';
                audioPlayer.play().catch(e => console.error('Audio play error:', e));
            } else if (message.type === 'MP4') {
                videoPlayer.src = mediaUrl;
                videoPlayer.style.display = 'block';
                videoPlayer.play().catch(e => console.error('Video play error:', e));
            }
        } else if (message.status === 'paused') {
            if (nowPlaying) {
                nowPlaying.textContent = 'Paused';
            }
            // We don't know what was playing, so just ensure everything is paused
            // If we wanted to keep the player visible, we'd need to know what was playing
            // For now, this is sufficient as per requirements
        }
    }

// Update connection status indicator
function updateConnectionStatus(connected) {
        const statusDot = document.querySelector('.status-dot');
        const statusText = document.getElementById('ws-text');

        if (statusDot && statusText) {
            if (connected) {
                statusDot.classList.add('connected');
                statusText.textContent = 'Connected';
            } else {
                statusDot.classList.remove('connected');
                statusText.textContent = 'Disconnected';
            }
        }
    }

// Add file to queue (leader only)
function addToQueue(fileId) {
        fetch(`${contextPath}/queue/add`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
            },
            body: `action=add&fileId=${fileId}`
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    console.log('File added to queue');
                    // Queue update will be broadcast via WebSocket
                } else {
                    alert('Failed to add file to queue: ' + (data.error || data.message));
                }
            })
            .catch(error => {
                console.error('Error:', error);
                alert('Error adding file to queue');
            });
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

        // Player Event Listeners (Leader Only)
        const audioPlayer = document.getElementById('audio-player');
        const videoPlayer = document.getElementById('video-player');

        [audioPlayer, videoPlayer].forEach(player => {
            if (!player) return;

            player.addEventListener('play', () => {
                if (isLeader()) sendPlayerAction('play');
            });

            player.addEventListener('pause', () => {
                if (isLeader()) sendPlayerAction('pause');
            });

            player.addEventListener('seeked', () => {
                if (isLeader()) sendPlayerAction('seek', { time: player.currentTime });
            });

            player.addEventListener('volumechange', () => {
                if (isLeader()) sendPlayerAction('volume', { level: player.volume });
            });
        });
    });

function isLeader() {
    const statusBadge = document.querySelector('.status-badge');
    return statusBadge && statusBadge.classList.contains('leader');
}

let isSyncing = false;

function sendPlayerAction(action, data = {}) {
    if (isSyncing) return; // Avoid loops

    console.log('Sending player action:', action, data);

    const params = new URLSearchParams();
    params.append('action', action);
    if (data.time !== undefined) params.append('time', data.time);
    if (data.level !== undefined) params.append('level', data.level);

    fetch(`${contextPath}/queue/control`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        },
        body: params
    }).catch(console.error);
}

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
