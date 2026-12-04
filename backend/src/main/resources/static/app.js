const map = L.map("map").setView([23.2599, 77.4126], 6);

let stompClient = null;

let selectedLatitude = null;
let selectedLongitude = null;
let selectedRadius = 50;

let selectedMarker = null;
let radiusCircle = null;

const aircraftMarkers = new Map();
const aircraftTrails = new Map();
const aircraftPositions = new Map();


// -----------------------------
// Map
// -----------------------------


L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap contributors'
}).addTo(map);



// -----------------------------
// Location selection
// -----------------------------

map.on("click", function (event) {

    const latitude = event.latlng.lat;
    const longitude = event.latlng.lng;

    console.log(
        "Selected:",
        latitude,
        longitude
    );


    // Remove old marker
    if (selectedMarker) {
        map.removeLayer(selectedMarker);
    }


    // Remove old radius
    if (radiusCircle) {
        map.removeLayer(radiusCircle);
    }


    // Create selected location marker
    selectedMarker = L.marker([
        latitude,
        longitude
    ]).addTo(map);


    selectedMarker
        .bindPopup(
            `
            <b>Selected Location</b><br>
            Latitude: ${latitude.toFixed(5)}<br>
            Longitude: ${longitude.toFixed(5)}
            `
        )
        .openPopup();


    // Create radius
    createRadiusCircle(
        latitude,
        longitude
    );


    // Update location text
    document.getElementById("location").textContent =
        `${latitude.toFixed(4)}, ${longitude.toFixed(4)}`;


    // Current radius
    const radius =
        Number(
            document.getElementById("radius").value
        );


    // Send selected location
    // through WebSocket
    sendLocationToWebSocket(
        latitude,
        longitude,
        radius
    );
});


// -----------------------------
// Radius change
// -----------------------------

document
    .getElementById("radius")
    .addEventListener(
        "change",
        function () {

            if (!selectedMarker) {
                return;
            }


            const position =
                selectedMarker.getLatLng();


            createRadiusCircle(
                position.lat,
                position.lng
            );


            sendLocationToWebSocket(
                position.lat,
                position.lng,
                Number(this.value)
            );
        }
    );


// -----------------------------
// Create radius circle
// -----------------------------

function createRadiusCircle(
    latitude,
    longitude
) {

    if (radiusCircle) {
        map.removeLayer(radiusCircle);
    }


    const radius =
        Number(
            document.getElementById("radius").value
        ) * 1000;


    radiusCircle = L.circle(
        [
            latitude,
            longitude
        ],
        {
            radius: radius,

            color: "#38bdf8",

            fillColor: "#38bdf8",

            fillOpacity: 0.08
        }
    ).addTo(map);
}


// -----------------------------
// REST fallback / testing
// -----------------------------

async function loadAircraft() {

    if (!selectedMarker) {
        return;
    }


    const position =
        selectedMarker.getLatLng();


    const radius =
        document.getElementById("radius").value;


    const url =
        `http://localhost:8080/api/aircraft` +
        `?lat=${position.lat}` +
        `&lon=${position.lng}` +
        `&radius=${radius}`;


    try {

        const response =
            await fetch(url);


        if (!response.ok) {

            throw new Error(
                `HTTP error: ${response.status}`
            );
        }


        const aircraft =
            await response.json();


        console.log(
            "Aircraft:",
            aircraft
        );


        updateAircraftMarkers(
            aircraft
        );


    } catch (error) {

        console.error(
            "Failed to load aircraft:",
            error
        );
    }
}


// -----------------------------
// Aircraft trail
// -----------------------------

function updateAircraftTrail(
    aircraft
) {

    const id =
        aircraft.icao24;


    const position = [
        aircraft.latitude,
        aircraft.longitude
    ];


    let positions =
        aircraftPositions.get(id);


    if (!positions) {

        positions = [];

        aircraftPositions.set(
            id,
            positions
        );
    }


    positions.push(position);


    // Keep last 10 positions
    if (positions.length > 10) {

        positions.shift();
    }


    let trail =
        aircraftTrails.get(id);


    if (!trail) {

        trail = L.polyline(
            positions,
            {
                color: "#00d4ff",

                weight: 2,

                opacity: 0.55
            }
        ).addTo(map);


        aircraftTrails.set(
            id,
            trail
        );

    } else {

        trail.setLatLngs(
            positions
        );
    }
}


// -----------------------------
// Update aircraft markers
// -----------------------------

function updateAircraftMarkers(
    aircraftList
) {

    if (!Array.isArray(aircraftList)) {

        console.error(
            "Invalid aircraft data:",
            aircraftList
        );

        return;
    }


    document
        .getElementById("aircraftCount")
        .textContent =
        aircraftList.filter(
            aircraft =>
                aircraft.latitude != null &&
                aircraft.longitude != null &&
                !aircraft.onGround
        ).length;


    const currentAircraft =
        new Set();


    aircraftList.forEach(
        aircraft => {

            // Invalid coordinates
            if (
                aircraft.latitude == null ||
                aircraft.longitude == null
            ) {
                return;
            }


            // Ignore ground aircraft
            if (aircraft.onGround) {
                return;
            }


            const id =
                aircraft.icao24;


            currentAircraft.add(id);


            updateAircraftMarker(
                aircraft
            );
        }
    );


    // Remove aircraft that disappeared
    aircraftMarkers.forEach(
        (marker, id) => {

            if (
                !currentAircraft.has(id)
            ) {

                map.removeLayer(
                    marker
                );


                aircraftMarkers.delete(
                    id
                );


                // Remove trail
                const trail =
                    aircraftTrails.get(id);


                if (trail) {

                    map.removeLayer(
                        trail
                    );


                    aircraftTrails.delete(
                        id
                    );
                }


                // Remove positions
                aircraftPositions.delete(
                    id
                );
            }
        }
    );
}


// -----------------------------
// Smooth aircraft animation
// -----------------------------

function animateAircraft(
    marker,
    from,
    to,
    duration
) {

    const startTime =
        performance.now();


    function animate(
        currentTime
    ) {

        const elapsed =
            currentTime -
            startTime;


        const progress =
            Math.min(
                elapsed / duration,
                1
            );


        // Smooth easing
        const easedProgress =
            progress * (2 - progress);


        const latitude =
            from.lat +
            (
                to.lat -
                from.lat
            ) *
            easedProgress;


        const longitude =
            from.lng +
            (
                to.lng -
                from.lng
            ) *
            easedProgress;


        marker.setLatLng([
            latitude,
            longitude
        ]);


        if (progress < 1) {

            requestAnimationFrame(
                animate
            );
        }
    }


    requestAnimationFrame(
        animate
    );
}


// -----------------------------
// Create / update marker
// -----------------------------

function updateAircraftMarker(
    aircraft
) {

    const id =
        aircraft.icao24;


    const newPosition = {

        lat:
            aircraft.latitude,

        lng:
            aircraft.longitude
    };


    // Update trail
    updateAircraftTrail(
        aircraft
    );


    let marker =
        aircraftMarkers.get(id);


    // -------------------------
    // New aircraft
    // -------------------------

    if (!marker) {

        marker = L.marker(
            [
                newPosition.lat,
                newPosition.lng
            ],
            {
                icon:
                    createAircraftIcon(
                        aircraft.heading
                    )
            }
        );


        marker
        .addTo(map)
        .bindPopup(
            createAircraftPopup(aircraft),
            {
                autoPan: false,
                closeButton: true,
                maxWidth: 260,
                minWidth: 200
            }
        );


        marker.previousPosition =
            newPosition;


        aircraftMarkers.set(
            id,
            marker
        );


        return;
    }


    // -------------------------
    // Existing aircraft
    // -------------------------

    const previousPosition =
        marker.previousPosition;


    if (previousPosition) {

        animateAircraft(
            marker,
            previousPosition,
            newPosition,
            9500
        );

    } else {

        marker.setLatLng([
            newPosition.lat,
            newPosition.lng
        ]);
    }


    // Store current position
    marker.previousPosition =
        newPosition;


    // Update direction
    marker.setIcon(
        createAircraftIcon(
            aircraft.heading
        )
    );


    // Update popup
    marker.setPopupContent(
        createAircraftPopup(
            aircraft
        )
    );
}


// -----------------------------
// Aircraft icon
// -----------------------------

function createAircraftIcon(
    heading
) {

    const rotation =
        heading ?? 0;


    return L.divIcon({

        className:
            "aircraft-icon",


        html: `
            <div
                style="
                    transform:
                        rotate(${rotation}deg);

                    width: 30px;

                    height: 30px;

                    filter:
                        drop-shadow(
                            0 0 5px
                            rgba(
                                0,
                                212,
                                255,
                                0.8
                            )
                        );
                "
            >

                <svg
                    width="30"
                    height="30"
                    viewBox="0 0 30 30"
                    xmlns="
                        http://www.w3.org/2000/svg
                    "
                >

                    <path
                        d="
                            M15 2
                            L18 12
                            L27 17
                            L27 20
                            L18 18
                            L18 27
                            L15 29
                            L12 27
                            L12 18
                            L3 20
                            L3 17
                            L12 12
                            Z
                        "
                        fill="#00d4ff"
                        stroke="#ffffff"
                        stroke-width="1.2"
                    />

                </svg>

            </div>
        `,


        iconSize: [
            30,
            30
        ],


        iconAnchor: [
            15,
            15
        ]
    });
}


// -----------------------------
// Aircraft popup
// -----------------------------



function createAircraftPopup(aircraft) {

    const safe = (value) => {
        return String(value ?? "Unavailable")
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#039;");
    };

    const altitude = aircraft.altitude != null
        ? `${Math.round(aircraft.altitude * 3.28084).toLocaleString()} ft`
        : "—";

    const speed = aircraft.speed != null
        ? `${Math.round(aircraft.speed * 1.94384)} kt`
        : "—";

    const heading = aircraft.heading != null
        ? `${Math.round(aircraft.heading)}°`
        : "—";

    const routeAvailable =
        aircraft.departureCode &&
        aircraft.arrivalCode;

    return `
        <div class="aircraft-popup compact-popup">

            <div class="popup-header">
                <div>
                    <div class="popup-callsign">
                        ${safe(aircraft.callsign || "Unknown flight")}
                    </div>

                    <div class="popup-country">
                        ${safe(aircraft.country)}
                    </div>
                </div>

                <span class="flight-status">
                    ${aircraft.onGround ? "Ground" : "Airborne"}
                </span>
            </div>

            <div class="compact-route">
                ${
                    routeAvailable
                    ? `
                        <div>
                            <strong>${safe(aircraft.departureCode)}</strong>
                            <span>${safe(aircraft.departureAirport)}</span>
                        </div>

                        <span class="route-arrow">→</span>

                        <div>
                            <strong>${safe(aircraft.arrivalCode)}</strong>
                            <span>${safe(aircraft.arrivalAirport)}</span>
                        </div>
                    `
                    : `
                        <span class="route-unavailable">
                            Route unavailable
                        </span>
                    `
                }
            </div>

            <div class="compact-aircraft">
                <strong>${safe(aircraft.aircraftType)}</strong>
                <span>${safe(aircraft.registration)}</span>
            </div>

            <div class="compact-stats">

                <div>
                    <strong>${altitude}</strong>
                    <span>Altitude</span>
                </div>

                <div>
                    <strong>${speed}</strong>
                    <span>Speed</span>
                </div>

                <div>
                    <strong>${heading}</strong>
                    <span>Heading</span>
                </div>

            </div>

        </div>
    `;
}





// -----------------------------
// Aircraft hover detection
// -----------------------------

let hoveredAircraftId = null;

window.showAircraftHoverAt = function (x, y) {

    const mousePoint = L.point(x, y);

    let nearestMarker = null;
    let nearestId = null;
    let minDistance = Infinity;

    aircraftMarkers.forEach((marker, id) => {

        const markerPoint = map.latLngToContainerPoint(
            marker.getLatLng()
        );

        const distance = markerPoint.distanceTo(mousePoint);

        if (distance < minDistance) {
            minDistance = distance;
            nearestMarker = marker;
            nearestId = id;
        }
    });

    // Show details when cursor is near an aircraft
    if (nearestMarker && minDistance <= 28) {

        if (hoveredAircraftId !== nearestId) {

            map.closePopup();

            nearestMarker.openPopup();

            hoveredAircraftId = nearestId;
        }

    } else {

        window.clearAircraftHover();
    }
};


window.clearAircraftHover = function () {

    if (hoveredAircraftId !== null) {

        map.closePopup();

        hoveredAircraftId = null;
    }
};



// -----------------------------
// Fullscreen
// -----------------------------

const fullscreenBtn =
    document.getElementById(
        "fullscreenBtn"
    );


fullscreenBtn.addEventListener(
    "click",
    async function () {

        if (!document.fullscreenElement) {

            await document
                .documentElement
                .requestFullscreen();


            fullscreenBtn.textContent =
                "⛶";

        } else {

            await document
                .exitFullscreen();


            fullscreenBtn.textContent =
                "⛶";
        }
    }
);


// -----------------------------
// Fullscreen map resize
// -----------------------------

document.addEventListener(
    "fullscreenchange",
    function () {

        setTimeout(
            () => {

                map.invalidateSize();

            },
            300
        );
    }
);


// -----------------------------
// WebSocket location
// -----------------------------

function sendLocationToWebSocket(
    lat,
    lon,
    radius
) {

    // Always remember latest selection
    selectedLatitude =
        lat;

    selectedLongitude =
        lon;

    selectedRadius =
        radius;


    // WebSocket isn't ready yet
    if (
        !stompClient ||
        !stompClient.connected
    ) {

        console.log(
            "WebSocket not connected yet"
        );

        return;
    }


    stompClient.publish({

        destination:
            "/app/aircraft",


        body:
            JSON.stringify({

                lat:
                    lat,

                lon:
                    lon,

                radius:
                    radius
            })
    });


    console.log(
        "Location sent:",
        lat,
        lon,
        radius
    );
}


// -----------------------------
// WebSocket connection
// -----------------------------

function connectWebSocket() {

    stompClient =
        new StompJs.Client({

            brokerURL:
                "ws://localhost:8080/ws",


            reconnectDelay:
                5000,


            onConnect:
                function () {

                    console.log(
                        "WebSocket connected"
                    );

                    document.getElementById(
    "liveText"
).textContent = "LIVE";

document.getElementById(
    "liveDot"
).style.background =
    "#00e676";


                    // Subscribe to aircraft updates
                    stompClient.subscribe(
                        "/topic/aircraft",
                        function (message) {

                            try {

                                const aircraft =
                                    JSON.parse(
                                        message.body
                                    );


                                console.log(
                                    "Live aircraft:",
                                    aircraft
                                );


                                updateAircraftMarkers(
                                    aircraft
                                );

                                document.getElementById(
    "lastUpdate"
).textContent =
    new Date().toLocaleTimeString();

                            } catch (error) {

                                console.error(
                                    "Invalid WebSocket data:",
                                    error
                                );
                            }
                        }
                    );


                    // If user selected location
                    // before WebSocket connected,
                    // send it now.
                    if (
                        selectedLatitude !== null &&
                        selectedLongitude !== null
                    ) {

                        sendLocationToWebSocket(
                            selectedLatitude,
                            selectedLongitude,
                            selectedRadius
                        );
                    }
                },


            onStompError:
                function (frame) {

                    console.error(
                        "WebSocket/STOMP error:",
                        frame
                    );

                    document.getElementById(
    "liveText"
).textContent =
    "OFFLINE";

document.getElementById(
    "liveDot"
).style.background =
    "#ff5252";
                },


            onWebSocketError:
                function (error) {

                    console.error(
                        "WebSocket connection error:",
                        error
                    );

                    document.getElementById(
    "liveText"
).textContent =
    "OFFLINE";

document.getElementById(
    "liveDot"
).style.background =
    "#ff5252";
                }
        });


    stompClient.activate();
}


// -----------------------------
// Start WebSocket
// -----------------------------

connectWebSocket();