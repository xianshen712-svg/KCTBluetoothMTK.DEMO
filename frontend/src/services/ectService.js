import axios from 'axios';

const API_BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:5000/api';

// Send ECT additional text to device
export const sendEctText = async (deviceId, additionalText) => {
  try {
    const token = localStorage.getItem('token');
    const response = await axios.post(
      `${API_BASE_URL}/ect/send-ect-text`,
      { 
        deviceId, 
        additionalText 
      },
      {
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`
        }
      }
    );
    
    return response.data;
  } catch (error) {
    console.error('Error sending ECT text:', error);
    throw error.response?.data || { message: 'Network error' };
  }
};

// Cancel SOS event
export const cancelSos = async (deviceId) => {
  try {
    const token = localStorage.getItem('token');
    const response = await axios.post(
      `${API_BASE_URL}/ect/cancel-sos`,
      { deviceId },
      {
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`
        }
      }
    );
    
    return response.data;
  } catch (error) {
    console.error('Error cancelling SOS:', error);
    throw error.response?.data || { message: 'Network error' };
  }
};

// Get SOS events by device ID
export const getSosEvents = async (deviceId) => {
  try {
    const token = localStorage.getItem('token');
    const response = await axios.get(
      `${API_BASE_URL}/ect/events/${deviceId}`,
      {
        headers: {
          'Content-Type': 'application/json',
          Authorization: `Bearer ${token}`
        }
      }
    );
    
    return response.data;
  } catch (error) {
    console.error('Error getting SOS events:', error);
    throw error.response?.data || { message: 'Network error' };
  }
};