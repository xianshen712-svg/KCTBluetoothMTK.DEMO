import React, { useState, useEffect } from 'react';
import { TextField, Button, Box, Typography, Paper, Grid, Alert } from '@mui/material';
import { useLocation } from 'react-router-dom';
import { sendEctText, cancelSos } from '../services/ectService';
import { useSocket } from '../utils/socket';

const EctPage = () => {
  const [additionalText, setAdditionalText] = useState('');
  const [status, setStatus] = useState('Ready');
  const [isConnected, setIsConnected] = useState(false);
  const [isSending, setIsSending] = useState(false);
  const [error, setError] = useState(null);
  const socket = useSocket();

  const location = useLocation();
  const deviceId = location.state?.deviceId || 'default-device-id';

  // Check if device is connected
  useEffect(() => {
    // In a real app, you would check actual device connection status
    setIsConnected(true);
    
    // Listen for SOS status updates
    if (socket) {
      socket.on('sos-status-change', (data) => {
        if (data.deviceId === deviceId) {
          setStatus(`${data.status} at ${new Date().toLocaleTimeString()}`);
        }
      });
    }

    return () => {
      if (socket) {
        socket.off('sos-status-change');
      }
    };
  }, [socket, deviceId]);

  const handleSendClick = async () => {
    if (!additionalText.trim()) {
      setError('Please enter some text to send');
      return;
    }

    if (!isConnected) {
      setError('Device not connected');
      return;
    }

    setError(null);
    setIsSending(true);

    try {
      const response = await sendEctText(deviceId, additionalText);
      
      if (response.success) {
        setStatus(`ECT text sent: "${additionalText}" at ${new Date().toLocaleTimeString()}`);
        setAdditionalText('');
      } else {
        setError(response.message || 'Failed to send ECT text');
      }
    } catch (err) {
      setError('An error occurred while sending ECT text');
      console.error(err);
    } finally {
      setIsSending(false);
    }
  };

  const handleCancelClick = async () => {
    if (!isConnected) {
      setError('Device not connected');
      return;
    }

    setError(null);
    setIsSending(true);

    try {
      const response = await cancelSos(deviceId);
      
      if (response.success) {
        setStatus(`SOS cancelled at ${new Date().toLocaleTimeString()}`);
      } else {
        setError(response.message || 'Failed to cancel SOS');
      }
    } catch (err) {
      setError('An error occurred while cancelling SOS');
      console.error(err);
    } finally {
      setIsSending(false);
    }
  };

  return (
    <Box sx={{ padding: 3 }}>
      <Typography variant="h4" gutterBottom>
        ECT/SOS Control Panel
      </Typography>
      
      <Paper elevation={3} sx={{ padding: 3, maxWidth: 600, margin: 'auto' }}>
        <Grid container spacing={2}>
          <Grid item xs={12}>
            <Typography variant="h6" color={isConnected ? 'success.main' : 'error.main'}>
              Device Status: {isConnected ? 'Connected' : 'Disconnected'} (ID: {deviceId})
            </Typography>
          </Grid>
          
          <Grid item xs={12}>
            <TextField
              fullWidth
              label="Additional Text for ECT"
              multiline
              rows={4}
              value={additionalText}
              onChange={(e) => setAdditionalText(e.target.value)}
              placeholder="Enter text to send with ECT request..."
            />
          </Grid>
          
          <Grid item xs={12}>
            <Button
              variant="contained"
              color="primary"
              fullWidth
              onClick={handleSendClick}
              disabled={!additionalText.trim() || !isConnected || isSending}
              size="large"
            >
              {isSending ? 'Sending...' : 'Send ECT Text'}
            </Button>
          </Grid>
          
          <Grid item xs={12}>
            <Button
              variant="outlined"
              color="error"
              fullWidth
              onClick={handleCancelClick}
              disabled={!isConnected || isSending}
              size="large"
            >
              Cancel SOS/ECT
            </Button>
          </Grid>
          
          <Grid item xs={12}>
            <Typography variant="h6">Current Status:</Typography>
            <Paper sx={{ padding: 2, backgroundColor: '#f5f5f5' }}>
              <Typography>{status}</Typography>
            </Paper>
          </Grid>
          
          {error && (
            <Grid item xs={12}>
              <Alert severity="error">{error}</Alert>
            </Grid>
          )}
        </Grid>
      </Paper>
    </Box>
  );
};

export default EctPage;