const { Sequelize } = require('sequelize');
const mysql = require('mysql2');

const dbName = process.env.DB_NAME || 'kct_bluetooth_db';
const dbUser = process.env.DB_USER || 'root';
const dbPassword = process.env.DB_PASSWORD || '';

const sequelize = new Sequelize(dbName, dbUser, dbPassword, {
  host: process.env.DB_HOST || 'localhost',
  dialect: 'mysql',
  logging: process.env.NODE_ENV === 'development' ? console.log : false,
  pool: {
    max: 10,
    min: 0,
    acquire: 30000,
    idle: 10000
  }
});

// Test the connection
const connectDB = async () => {
  try {
    await sequelize.authenticate();
    console.log('MySQL database connected...');
  } catch (err) {
    console.error('Unable to connect to the database:', err);
    process.exit(1);
  }
};

// Define models
const User = sequelize.define('User', {
  id: {
    type: Sequelize.INTEGER,
    primaryKey: true,
    autoIncrement: true
  },
  username: {
    type: Sequelize.STRING,
    allowNull: false,
    unique: true
  },
  email: {
    type: Sequelize.STRING,
    allowNull: false,
    unique: true
  },
  phone_number: {
    type: Sequelize.STRING,
    allowNull: true
  },
  emergency_contact: {
    type: Sequelize.STRING,
    allowNull: true
  },
  created_at: {
    type: Sequelize.DATE,
    defaultValue: Sequelize.NOW
  },
  updated_at: {
    type: Sequelize.DATE,
    defaultValue: Sequelize.NOW,
    onUpdate: Sequelize.NOW
  }
}, {
  tableName: 'users',
  timestamps: false
});

const Device = sequelize.define('Device', {
  id: {
    type: Sequelize.INTEGER,
    primaryKey: true,
    autoIncrement: true
  },
  device_id: {
    type: Sequelize.STRING,
    allowNull: false,
    unique: true
  },
  device_name: {
    type: Sequelize.STRING,
    allowNull: true
  },
  user_id: {
    type: Sequelize.INTEGER,
    allowNull: true,
    references: {
      model: 'users',
      key: 'id'
    }
  },
  status: {
    type: Sequelize.ENUM('active', 'inactive', 'lost'),
    defaultValue: 'active'
  },
  last_connected: {
    type: Sequelize.DATE
  },
  created_at: {
    type: Sequelize.DATE,
    defaultValue: Sequelize.NOW
  }
}, {
  tableName: 'devices',
  timestamps: false
});

const SosEvent = sequelize.define('SosEvent', {
  id: {
    type: Sequelize.INTEGER,
    primaryKey: true,
    autoIncrement: true
  },
  device_id: {
    type: Sequelize.INTEGER,
    allowNull: false,
    references: {
      model: 'devices',
      key: 'id'
    }
  },
  user_id: {
    type: Sequelize.INTEGER,
    allowNull: true,
    references: {
      model: 'users',
      key: 'id'
    }
  },
  event_type: {
    type: Sequelize.ENUM('sos_call', 'sos_cancel', 'ect_request', 'ect_response'),
    allowNull: false
  },
  additional_text: {
    type: Sequelize.TEXT
  },
  location_lat: {
    type: Sequelize.DECIMAL(10, 8)
  },
  location_lng: {
    type: Sequelize.DECIMAL(11, 8)
  },
  timestamp: {
    type: Sequelize.DATE,
    defaultValue: Sequelize.NOW
  },
  status: {
    type: Sequelize.ENUM('pending', 'processed', 'resolved'),
    defaultValue: 'pending'
  }
}, {
  tableName: 'sos_events',
  timestamps: false
});

// Associations
User.hasMany(Device, { foreignKey: 'user_id' });
Device.belongsTo(User, { foreignKey: 'user_id' });

Device.hasMany(SosEvent, { foreignKey: 'device_id' });
SosEvent.belongsTo(Device, { foreignKey: 'device_id' });

User.hasMany(SosEvent, { foreignKey: 'user_id' });
SosEvent.belongsTo(User, { foreignKey: 'user_id' });

module.exports = {
  sequelize,
  connectDB,
  User,
  Device,
  SosEvent
};