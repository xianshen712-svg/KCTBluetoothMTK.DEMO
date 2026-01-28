const { SosEvent } = require('../models');

// @desc    Create a new SOS event
// @route   POST /api/ect/send-ect-text
// @access  Private
const createSOSEvent = async ({ deviceId, userId, eventType, additionalText }) => {
  try {
    const newEvent = await SosEvent.create({
      device_id: deviceId,
      user_id: userId,
      event_type: eventType,
      additional_text: additionalText,
      status: 'pending'
    });

    return {
      success: true,
      message: 'SOS event created successfully',
      data: newEvent
    };
  } catch (error) {
    throw error;
  }
};

// @desc    Cancel an SOS event
// @route   POST /api/ect/cancel-sos
// @access  Private
const cancelSOSEvent = async ({ deviceId, userId, eventType }) => {
  try {
    const result = await SosEvent.update(
      { status: 'resolved' },
      {
        where: {
          device_id: deviceId,
          user_id: userId,
          status: 'pending'
        }
      }
    );

    if (result[0] > 0) {
      return {
        success: true,
        message: 'SOS event cancelled successfully'
      };
    } else {
      return {
        success: false,
        message: 'No pending SOS events found to cancel'
      };
    }
  } catch (error) {
    throw error;
  }
};

// @desc    Get SOS events by device ID
// @route   GET /api/ect/events/:deviceId
// @access  Private
const getSOSEventsByDevice = async (deviceId, userId) => {
  try {
    const events = await SosEvent.findAll({
      where: {
        device_id: deviceId,
        user_id: userId
      },
      order: [['timestamp', 'DESC']]
    });

    return {
      success: true,
      count: events.length,
      data: events
    };
  } catch (error) {
    throw error;
  }
};

// @desc    Update SOS event status
// @route   PUT /api/ect/event/:id/status
// @access  Private
const updateSOSEventStatus = async (eventId, status) => {
  try {
    const result = await SosEvent.update(
      { status },
      { where: { id: eventId } }
    );

    if (result[0] > 0) {
      return {
        success: true,
        message: 'SOS event status updated successfully'
      };
    } else {
      return {
        success: false,
        message: 'SOS event not found'
      };
    }
  } catch (error) {
    throw error;
  }
};

module.exports = {
  createSOSEvent,
  cancelSOSEvent,
  getSOSEventsByDevice,
  updateSOSEventStatus
};