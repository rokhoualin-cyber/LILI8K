# QR relay delivery fix

- QR submission is not shown as successful TV delivery until the TV confirms it.
- The relay retains the subscription until the TV persists it and sends authenticated `/api/ack`.
- `/api/take` is retryable; a transient app interruption no longer destroys the queued subscription.
- The phone confirmation page polls `/api/status` and confirms only after TV acknowledgement.
- Session data is cleared by the existing 10-minute expiry alarm.
