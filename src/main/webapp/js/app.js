// JAM-RAFT Client-Side JavaScript

// WebSocket connection
let ws = null;
let wsReconnectAttempts = 0;
let wsReconnectTimeout = null;
const MAX_RECONNECT_ATTEMPTS = 10;
const contextPath = window.location.pathname.substring(0, window.location.pathname.indexOf('/', 1));

// Initialize WebSocket connection
function initWebSocket() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const userId = document.body.dataset.userId;

    // Validate userId before connecting
    if (!userId || userId === 'null' || userId === 'undefined' || userId.trim() === '') {
        console.error('Cannot initialize WebSocket: Invalid userId');
        updateConnectionStatus(false);
        return; // Don't retry if userId is invalid
    }

    // Check if we've exceeded max reconnect attempts
    if (wsReconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
        console.error('Max WebSocket reconnection attempts reached. Stopping reconnection.');
        updateConnectionStatus(false);
        return;
    }

    // Close existing connection if any
    if (ws && ws.readyState !== WebSocket.CLOSED) {
        console.log('Closing existing WebSocket connection');
        ws.close();
    }

    const wsUrl = `${protocol}//${window.location.host}${contextPath}/ws/state?userId=${userId}`;
    console.log('Connecting WebSocket to:', wsUrl);

    try {
        ws = new WebSocket(wsUrl);
    } catch (e) {
        console.error('Error creating WebSocket:', e);
        scheduleReconnect();
        return;
    }

    ws.onopen = function () {
        console.log('WebSocket connected successfully');
        wsReconnectAttempts = 0; // Reset counter on successful connection
        updateConnectionStatus(true);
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

    ws.onclose = function (event) {
        console.log('WebSocket closed. Code:', event.code, 'Reason:', event.reason);
        updateConnectionStatus(false);
        stopHeartbeat();

        // Only reconnect if it wasn't a clean close initiated by user (e.g., page navigation)
        if (event.code !== 1000 && event.code !== 1001) {
            scheduleReconnect();
        } else {
            console.log('WebSocket closed cleanly, not reconnecting');
        }
    };
}

function scheduleReconnect() {
    if (wsReconnectTimeout) {
        clearTimeout(wsReconnectTimeout);
    }

    wsReconnectAttempts++;
    const delay = Math.min(1000 * Math.pow(2, wsReconnectAttempts - 1), 30000); // Exponential backoff, max 30s
    console.log(`Scheduling WebSocket reconnect attempt ${wsReconnectAttempts} in ${delay}ms`);

    wsReconnectTimeout = setTimeout(() => {
        initWebSocket();
    }, delay);
}

let heartbeatInterval;

function startHeartbeat() {
    stopHeartbeat();
    heartbeatInterval = setInterval(() => {
        if (ws && ws.readyState === WebSocket.OPEN) {
            ws.send("ping");
        }
    }, 30000);
}

function stopHeartbeat() {
    if (heartbeatInterval) {
        clearInterval(heartbeatInterval);
        heartbeatInterval = null;
    }
}

// Update connection status in UI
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
        case 'libraryUpdate':
            window.location.reload();
            break;
    }
}

// Handle leader change
function handleLeaderChange(newLeaderId) {
    console.log('Leader changed to:', newLeaderId);

    const statusBadge = document.querySelector('.status-badge');
    const claimBtn = document.getElementById('claim-leadership-btn');

    if (statusBadge) {
        const currentUserId = parseInt(document.body.dataset.userId);

        // Handle no leader case
        if (newLeaderId === -1 || newLeaderId === null || newLeaderId === undefined) {
            statusBadge.className = 'status-badge follower';
            statusBadge.textContent = '👥 No Leader';

            // Show claim leadership button
            if (!claimBtn) {
                const statusBar = document.querySelector('.status-bar');
                if (statusBar) {
                    const btn = document.createElement('button');
                    btn.id = 'claim-leadership-btn';
                    btn.className = 'btn btn-warning';
                    btn.onclick = claimLeadership;
                    btn.textContent = '👑 Become Leader';
                    statusBar.appendChild(btn);
                }
            } else {
                claimBtn.style.display = 'inline-block';
            }

            // Hide leader controls
            const controls = document.querySelector('.leader-controls');
            if (controls) {
                controls.style.display = 'none';
            }

            // Hide "All Media" section
            const allMediaCard = document.querySelector('.all-media-card');
            if (allMediaCard) {
                allMediaCard.style.display = 'none';
            }
            return;
        }

        // Hide claim leadership button when there is a leader
        if (claimBtn) {
            claimBtn.style.display = 'none';
        }

        if (newLeaderId === currentUserId) {
            statusBadge.className = 'status-badge leader';
            statusBadge.textContent = '👑 You are the LEADER';

            // Show leader controls if they exist
            const controls = document.querySelector('.leader-controls');
            if (controls) {
                controls.style.display = 'flex';
            }

            // Show "All Media" section if it exists
            const allMediaCard = document.querySelector('.all-media-card');
            if (allMediaCard) {
                allMediaCard.style.display = 'block';
            }
        } else {
            statusBadge.className = 'status-badge follower';
            statusBadge.textContent = `👥 Follower (Leader: User #${newLeaderId})`;

            // Hide leader controls
            const controls = document.querySelector('.leader-controls');
            if (controls) {
                controls.style.display = 'none';
            }

            // Hide "All Media" section
            const allMediaCard = document.querySelector('.all-media-card');
            if (allMediaCard) {
                allMediaCard.style.display = 'none';
            }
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

    // Check if current user is leader
    const statusBadge = document.querySelector('.status-badge');
    const isLeader = statusBadge && statusBadge.classList.contains('leader');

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

        const deleteButton = isLeader
            ? `<button class="btn btn-sm btn-danger" onclick="removeFromQueue(${entry.logIndex})" style="margin-left: 10px;">🗑️</button>`
            : '';

        html += `
            <div class="queue-item ${entry.status}">
                <div class="queue-info">
                    <span class="queue-filename">${entry.filename}</span>
                    <span class="queue-status">${statusText}</span>
                </div>
                ${deleteButton}
            </div>
        `;
    });
    queueList.innerHTML = html;
}

// Handle playback status change
function handlePlaybackStatus(message) {
    console.log('Playback status:', message);

    const audioPlayer = document.getElementById('audio-player');
    const videoPlayer = document.getElementById('video-player');
    const nowPlaying = document.getElementById('now-playing');

    if (!audioPlayer || !videoPlayer || !nowPlaying) {
        console.error('Media players not found');
        return;
    }

    if (message.status === 'playing' && message.fileId && message.filename) {
        // Determine media type
        const isVideo = message.type === 'MP4' || message.filename.toLowerCase().endsWith('.mp4');
        const mediaUrl = `${contextPath}/media/download/${message.fileId}`;

        // Hide both players first
        audioPlayer.style.display = 'none';
        videoPlayer.style.display = 'none';

        // Select appropriate player
        const player = isVideo ? videoPlayer : audioPlayer;

        // Only reload if different file
        if (player.src !== mediaUrl && !player.src.endsWith(mediaUrl)) {
            player.src = mediaUrl;
            player.load();
        }

        // Show the player and update UI
        player.style.display = 'block';
        nowPlaying.textContent = `Now Playing: ${message.filename}`;

        // Play the media
        player.play().catch(e => {
            console.error('Error playing media:', e);
            // Some browsers block autoplay, show message to user
            nowPlaying.textContent = `Ready to play: ${message.filename} (Click play button)`;
        });

    } else if (message.status === 'paused') {
        // Pause both players
        audioPlayer.pause();
        videoPlayer.pause();
        nowPlaying.textContent = 'Paused';

    } else if (message.status === 'stopped') {
        // Stop and reset both players
        audioPlayer.pause();
        videoPlayer.pause();
        audioPlayer.currentTime = 0;
        videoPlayer.currentTime = 0;
        audioPlayer.style.display = 'none';
        videoPlayer.style.display = 'none';
        nowPlaying.textContent = 'No media playing';
    }

    // Update queue UI
    handleQueueUpdate();
}

// Handle sync message
function handleSyncMessage(message) {
    console.log('Sync message:', message);
}

// Add file to queue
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

// Claim leadership manually
function claimLeadership() {
    if (!confirm('Do you want to become the leader?')) return;

    const btn = document.getElementById('claim-leadership-btn');
    if (btn) {
        btn.disabled = true;
        btn.textContent = 'Claiming...';
    }

    fetch(`${contextPath}/api/claim-leadership`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/x-www-form-urlencoded',
        }
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            alert('✓ ' + data.message);
            // Update UI or reload to reflect leadership
            setTimeout(() => {
                window.location.reload();
            }, 500);
        } else {
            alert('✗ ' + (data.error || data.message));
            if (btn) {
                btn.disabled = false;
                btn.textContent = '👑 Become Leader';
            }
        }
    })
    .catch(error => {
        console.error('Error:', error);
        alert('Error claiming leadership');
        if (btn) {
            btn.disabled = false;
            btn.textContent = '👑 Become Leader';
        }
    });
}

// Modal functions
function showModal(title, message, isSuccess) {
    const modal = document.getElementById('uploadModal');
    const modalIcon = document.getElementById('modalIcon');
    const modalTitle = document.getElementById('modalTitle');
    const modalMessage = document.getElementById('modalMessage');
    const modalBtn = document.getElementById('modalBtn');
    const closeModal = document.querySelector('.close-modal');

    if (!modal) return;

    // Set content
    modalTitle.textContent = title;
    modalMessage.textContent = message;
    modalIcon.textContent = isSuccess ? '✅' : '❌';
    modalIcon.className = 'modal-icon ' + (isSuccess ? 'success' : 'error');

    // Show modal
    modal.style.display = 'block';

    // Close handlers
    const closeHandler = () => {
        modal.style.display = 'none';
    };

    modalBtn.onclick = closeHandler;
    closeModal.onclick = closeHandler;

    window.onclick = (event) => {
        if (event.target === modal) {
            closeHandler();
        }
    };
}

// DOM Ready
document.addEventListener('DOMContentLoaded', function () {
    // File input handler
    const fileInput = document.getElementById('file-input');
    const fileName = document.getElementById('file-name');

    if (fileInput && fileName) {
        fileInput.addEventListener('change', function () {
            if (this.files && this.files[0]) {
                fileName.textContent = this.files[0].name;
            }
        });
    }

    // Setup media player event listeners
    const audioPlayer = document.getElementById('audio-player');
    const videoPlayer = document.getElementById('video-player');

    if (audioPlayer) {
        audioPlayer.addEventListener('ended', function() {
            console.log('Audio playback ended');
            handleMediaEnded();
        });

        audioPlayer.addEventListener('error', function(e) {
            console.error('Audio player error:', e);
            showErrorMessage('Error playing audio file');
        });
    }

    if (videoPlayer) {
        videoPlayer.addEventListener('ended', function() {
            console.log('Video playback ended');
            handleMediaEnded();
        });

        videoPlayer.addEventListener('error', function(e) {
            console.error('Video player error:', e);
            showErrorMessage('Error playing video file');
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
                    showModal(
                        'Upload Successful!',
                        'Your file "' + data.filename + '" has been uploaded successfully.',
                        true
                    );
                    this.reset();
                    document.getElementById('file-name').textContent = 'Choose MP3 or MP4 file...';

                    // En lugar de recargar la página, actualizar la biblioteca dinámicamente
                    // Esto preserva el WebSocket y el liderazgo
                    setTimeout(() => {
                        refreshLibrary();
                    }, 500);
                } else {
                    showModal(
                        'Upload Failed',
                        data.error || data.message || 'An error occurred while uploading the file.',
                        false
                    );
                }
            })
            .catch(error => {
                console.error('Error:', error);
                showModal(
                    'Upload Error',
                    'Network error occurred. Please try again.',
                    false
                );
            })
            .finally(() => {
                submitBtn.disabled = false;
                submitBtn.textContent = originalText;
            });
        });
    }
});

// Handle when media playback ends
function handleMediaEnded() {
    console.log('Media ended, notifying server to advance queue');

    // Only leader should trigger finish
    const currentUserId = parseInt(document.body.dataset.userId);
    const statusBadge = document.querySelector('.status-badge');

    if (statusBadge && statusBadge.classList.contains('leader')) {
        fetch(`${contextPath}/queue/finish`, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/x-www-form-urlencoded',
            },
            body: 'action=finish'
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                console.log('Playback finished, moving to next');
            } else {
                console.error('Failed to finish playback:', data.message);
            }
        })
        .catch(error => {
            console.error('Error finishing playback:', error);
        });
    }
}

// Show error message to user
function showErrorMessage(message) {
    const nowPlaying = document.getElementById('now-playing');
    if (nowPlaying) {
        nowPlaying.textContent = '⚠️ ' + message;
        nowPlaying.style.color = '#ef4444';

        setTimeout(() => {
            nowPlaying.style.color = '';
        }, 5000);
    }
}

// Refresh library without reloading page
function refreshLibrary() {
    console.log('Refreshing library...');

    // Fetch updated library data
    fetch(`${contextPath}/api/library`)
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                updateLibraryUI(data.userFiles, data.allFiles);
                console.log('Library updated successfully');
            } else {
                console.error('Failed to refresh library');
                // Fallback to reload if API fails
                setTimeout(() => window.location.reload(), 1000);
            }
        })
        .catch(error => {
            console.error('Error refreshing library:', error);
            // Fallback to reload on error
            setTimeout(() => window.location.reload(), 1000);
        });
}

// Update library UI with new data
function updateLibraryUI(userFiles, allFiles) {
    // Update user's library
    const userLibrary = document.querySelector('.library-card .media-list');
    if (userLibrary && userFiles) {
        if (userFiles.length === 0) {
            userLibrary.innerHTML = '<p class="empty-state">No files uploaded yet</p>';
        } else {
            let html = '';
            userFiles.forEach(file => {
                const icon = file.type === 'MP3' ? '🎵' : '🎬';
                const isLeader = document.querySelector('.status-badge')?.classList.contains('leader');
                const queueButton = isLeader
                    ? `<button class="btn btn-sm" onclick="addToQueue(${file.fileId})">+ Queue</button>`
                    : '';

                html += `
                    <div class="media-item">
                        <span class="media-icon">${icon}</span>
                        <span class="media-name">${file.filename}</span>
                        <div class="media-actions">
                            ${queueButton}
                            <a href="${contextPath}/media/download/${file.fileId}" class="btn btn-sm">Download</a>
                        </div>
                    </div>
                `;
            });
            userLibrary.innerHTML = html;
        }
    }

    // Update all media (only visible for leader)
    const allMediaLibrary = document.querySelector('.all-media-card .media-list');
    if (allMediaLibrary && allFiles) {
        let html = '';
        allFiles.forEach(file => {
            const icon = file.type === 'MP3' ? '🎵' : '🎬';
            html += `
                <div class="media-item">
                    <span class="media-icon">${icon}</span>
                    <span class="media-name">${file.filename}</span>
                    <button class="btn btn-sm" onclick="addToQueue(${file.fileId})">+ Add to Queue</button>
                </div>
            `;
        });
        allMediaLibrary.innerHTML = html;
    }
}

// Clean up WebSocket on page unload
window.addEventListener('beforeunload', function() {
    console.log('Page unloading, closing WebSocket');
    wsReconnectAttempts = MAX_RECONNECT_ATTEMPTS; // Prevent reconnection
    if (wsReconnectTimeout) {
        clearTimeout(wsReconnectTimeout);
    }
    if (ws) {
        ws.close(1000, 'Page unloading');
    }
});

