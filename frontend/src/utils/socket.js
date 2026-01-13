import { io } from 'socket.io-client';

let socket;

// Initialize socket connection
export const initSocket = (token) => {
  if (socket) {
    socket.disconnect();
  }

  socket = io(process.env.REACT_APP_API_URL || 'http://localhost:5000', {
    auth: {
      token: token
    }
  });

  return socket;
};

// Get current socket instance
export const getSocket = () => {
  return socket;
};

// Custom hook to use socket in components
export const useSocket = () => {
  return socket;
};

// Disconnect socket
export const disconnectSocket = () => {
  if (socket) {
    socket.disconnect();
    socket = null;
  }
};